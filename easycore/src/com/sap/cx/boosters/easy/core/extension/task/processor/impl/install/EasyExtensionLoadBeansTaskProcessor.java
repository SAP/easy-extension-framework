/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import de.hybris.platform.core.Registry;
import groovy.lang.Binding;
import groovy.lang.GroovyClassLoader;
import groovy.lang.GroovyShell;
import groovy.lang.MissingPropertyException;
import groovy.lang.Script;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.codehaus.groovy.runtime.InvokerHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_BEANS_GROOVY;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} to load easy beans
 * (EasyBeans.groovy) for an easy extension
 */
public class EasyExtensionLoadBeansTaskProcessor extends AbstractEasyExtensionGroovyTaskProcessor {

    /**
     * The logger constant for {@link EasyExtensionLoadBeansTaskProcessor}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadBeansTaskProcessor.class);

    private EasyClassesRegistry easyClassesRegistry;

    /**
     * Simple extension of groovy.lang.Binding to resolve spring beans names and aliases
     */
    static class ApplicationContextAwareBinding extends Binding {

        private final ApplicationContext context;

        public ApplicationContextAwareBinding(ApplicationContext context) {
            this.context = context;
        }

        @Override
        public Object getVariable(String name) {

            if (hasVariable(name)) {
                return super.getVariable(name);
            } else {
                try {
                    return context.getBean(name);
                } catch (BeansException e) {
                    throw new MissingPropertyException(name, this.getClass());
                }
            }

        }

    }

    @Override
    public void processTask(EasyExtensionTaskModel task) {
        EasyExtensionModel extension = getExtension(task);
        EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing load beans task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing load beans task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));

        try {
            loadBeans(task);
        } catch (MultipleCompilationErrorsException exception) {
            throw new EasyExtensionTaskProcessingException("Groovy compilation error occurred", exception);
        }

        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executed load beans task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));

        LOG.info("Executed load beans task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
    }

    /**
     * Validates if the (EasyBeans.groovy) file exists and performs its load operation for the application context
     *
     * @param task the easy extension task
     */
    private void loadBeans(final EasyExtensionTaskModel task) {
        EasyExtensionModel extension = getExtension(task);
        EasyEventTypeEnum eventType = getEventType(task);
        boolean startup = Boolean.TRUE.equals(task.getLocalEvent().getGlobalEvent().getStartup());
        // Compute the path once so the existence check and compilation always use the same slot.
        String groovySrcExtensionPath = getGroovySrcExtensionPath(extension, eventType, startup);
        if (!Files.exists(Path.of(groovySrcExtensionPath, EASY_BEANS_GROOVY))) {
            LOG.debug("Loading beans for Easy Extension '{}' skipped. File '{}' is missing in directory: {}", extension.getId(), EASY_BEANS_GROOVY, groovySrcExtensionPath);
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Loading beans for Easy Extension '%s' skipped. File '%s' is missing in directory: %s", extension.getId(), EASY_BEANS_GROOVY, groovySrcExtensionPath));
            return;
        }

        LOG.debug("Loading beans for Easy Extension {}...", extension.getName());

        this.loadBeansWithGroovyEngine(task, groovySrcExtensionPath);
    }

    /**
     * Compiles the {@code EasyBeans.groovy} script using the single shared
     * {@link GroovyClassLoader} provided by the {@link EasyClassesRegistry}.
     * <p>
     * Unlike {@link groovy.util.GroovyScriptEngine} - which always wraps the given class loader
     * in its own per-instance child {@code GroovyClassLoader} - compiling the script
     * directly with the registry class loader guarantees that the beans of every easy
     * extension are loaded by one and the same class loader.
     *
     * @param extensionPath the path to the extension's Groovy source directory
     * @return the compiled {@code EasyBeans.groovy} script class
     */
    private Class<?> compileBeansScript(String extensionPath) {

        GroovyClassLoader groovyClassLoader = easyClassesRegistry.getGroovyClassLoader();

        // Synchronize on the shared class loader: addClasspath and parseClass both mutate its
        // internal URL list, and concurrent installs would race on that shared mutable state.
        synchronized (groovyClassLoader) {
            // On reinstall the old flip/flop slot path is still registered; leaving it active
            // means the class loader may resolve helper imports from the stale compiled classes
            // in the old slot rather than the new slot. Remove sibling slot entries first.
            if (groovyClassLoader instanceof com.sap.cx.boosters.easy.core.registry.impl.EasyGroovyClassLoader easyGcl) {
                easyGcl.removeStaleClasspaths(extensionPath);
            }
            groovyClassLoader.addClasspath(extensionPath);

            if (LOG.isDebugEnabled()) {
                for (Class<?> clazz : groovyClassLoader.getLoadedClasses()) {
                    LOG.debug("Loaded class: {}", clazz.getName());
                }
            }

            File beansFile = Path.of(extensionPath, EASY_BEANS_GROOVY).toFile();
            try {
                LOG.info("EasyExtensionLoadBeansTaskProcessor - Compiling {} with the shared Easy class loader for path: {}", EASY_BEANS_GROOVY, extensionPath);
                return groovyClassLoader.parseClass(beansFile);
            } catch (IOException e) {
                throw new EasyExtensionTaskProcessingException("Failed to compile " + EASY_BEANS_GROOVY + " for path: " + extensionPath, e);
            }
        }
    }

    /**
     * Performs its load operation easy beans in the application context
     *
     * @param task the easy extension task
     */
    private void loadBeansWithGroovyEngine(final EasyExtensionTaskModel task, final String extensionPath) {

        final var start = Instant.now();

        final var extension = getExtension(task);

        try {

            final var binding = new ApplicationContextAwareBinding(Registry.getCoreApplicationContext());
            binding.setVariable("spring", Registry.getCoreApplicationContext());

            // examples to retrieve the springWebContext in EasyBeans.groovy
            //   springWeb['/occ']
            //   springWeb['/occ/springmvc-v2']

            // LoadBeansService is a groovy class that is not visible here
            var shell = new GroovyShell();
            shell.setVariable("loadBeansService", Registry.getCoreApplicationContext().getBean("loadBeansService"));
            binding.setVariable("springWeb", shell.evaluate("loadBeansService.springWebContexts"));

            binding.setVariable("extension", extension);
            binding.setVariable("logger", LoggerFactory.getLogger("easy." + extension.getId()));

            final var scriptClass = compileBeansScript(extensionPath);
            final Script script = InvokerHelper.createScript(scriptClass, binding);
            script.run();

            final var end = Instant.now();
            final var timeElapsed = Duration.between(start, end);
            LOG.debug("Easy Extension {} beans loaded in {} ms", extension.getName(), timeElapsed.toMillis());

        } catch (final Exception exception) {
            LOG.debug("Load beans for Easy Extension '{}' failed.", extension.getName());
            throw new EasyExtensionTaskProcessingException(exception.getMessage(), exception);
        }

    }

    public void setEasyClassesRegistry(EasyClassesRegistry easyClassesRegistry) {
        this.easyClassesRegistry = easyClassesRegistry;
    }

    @Override
    public void evictCacheForExtension(String extensionId) {
        super.evictCacheForExtension(extensionId);
        GroovyClassLoader groovyClassLoader = easyClassesRegistry.getGroovyClassLoader();
        synchronized (groovyClassLoader) {
            if (groovyClassLoader instanceof com.sap.cx.boosters.easy.core.registry.impl.EasyGroovyClassLoader easyGcl) {
                easyGcl.removeClasspathsForExtension(extensionId);
            }
        }
    }

}
