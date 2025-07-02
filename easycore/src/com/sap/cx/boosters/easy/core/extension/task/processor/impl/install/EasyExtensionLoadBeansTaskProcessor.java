/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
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
import groovy.util.GroovyScriptEngine;
import groovy.util.ResourceException;
import groovy.util.ScriptException;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.codehaus.groovy.control.customizers.ImportCustomizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_BEANS_GROOVY;
import static com.sap.cx.boosters.easy.core.registry.impl.DefaultEasyClassesRegistry.DSL_STATIC_IMPORT;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} to load easy beans
 * (EasyBeans.groovy) for an easy extension
 */
public class EasyExtensionLoadBeansTaskProcessor extends AbstractEasyExtensionGroovyTaskProcessor {

    /**
     * The logger constant for {@link EasyExtensionLoadBeansTaskProcessor}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadBeansTaskProcessor.class);

    /**
     * The instance of {@link EasyExtensionService}
     */
    private EasyExtensionService easyExtensionService;

    private EasyClassesRegistry easyClassesRegistry;

    private final Map<String, GroovyScriptEngine> groovyScriptEngineCache = new ConcurrentHashMap<>();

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
        String groovySrcExtensionPath = getGroovySrcExtensionPath(extension, eventType);
        if (!Files.exists(Path.of(groovySrcExtensionPath, EASY_BEANS_GROOVY))) {
            LOG.debug("Loading beans for Easy Extension '{}' skipped. File '{}' is missing in directory: {}", extension.getId(), EASY_BEANS_GROOVY, groovySrcExtensionPath);
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Loading beans for Easy Extension '%s' skipped. File '%s' is missing in directory: %s", extension.getId(), EASY_BEANS_GROOVY, groovySrcExtensionPath));
            return;
        }

        LOG.debug("Loading beans for Easy Extension {}...", extension.getName());

        this.loadBeansWithGroovyEngine(task);
    }

    /**
     * Build groovy script engine
     *
     * @param extension the easy extension
     * @param eventType the event type
     * @return the groovy scripting engine
     * @throws IOException       if unable to read extension files
     * @throws ScriptException   if there are errors in groovy classes
     * @throws ResourceException if there are errors while loading groovy script
     */
    private GroovyScriptEngine buildGroovyEngine(EasyExtensionModel extension, EasyEventTypeEnum eventType) throws IOException, ScriptException, ResourceException {

        String extensionPath = getGroovySrcExtensionPath(extension, eventType);
        // Check if GroovyScriptEngine already exists for the path
            try {
                GroovyScriptEngine engine;
                if(groovyScriptEngineCache.containsKey(extension.getId())) {
                    engine = groovyScriptEngineCache.get(extension.getId());
                    LOG.info("EasyExtensionLoadBeansTaskProcessor - Reusing GroovyScriptEngine for path: {}", extensionPath);
                }
                else {
                    engine = new GroovyScriptEngine(extensionPath, easyClassesRegistry.getGroovyClassLoader());
                    groovyScriptEngineCache.put(extension.getId(), engine);
                    LOG.info("EasyExtensionLoadBeansTaskProcessor - Creating GroovyScriptEngine for path: {}", extensionPath);
                }

                GroovyClassLoader groovyClassLoader = easyClassesRegistry.getGroovyClassLoader();
                Class classes[]  = groovyClassLoader.getLoadedClasses();

                Arrays.stream(classes)
                        .forEach(clazz -> LOG.info("Loaded class: {}", clazz.getName()));


                var importCustomizer = new ImportCustomizer();
                importCustomizer.addStaticStars(DSL_STATIC_IMPORT);
                engine.getConfig().addCompilationCustomizers(importCustomizer);
                engine.loadScriptByName(EASY_BEANS_GROOVY);
                return engine;
            } catch (IOException | ScriptException | ResourceException e) {
                throw new RuntimeException("Failed to create GroovyScriptEngine for path: " + extensionPath, e);
            }
    }

    /**
     * Performs its load operation easy beans in the application context
     *
     * @param task the easy extension task
     */
    private void loadBeansWithGroovyEngine(final EasyExtensionTaskModel task) {

        final var start = Instant.now();

        final var extension = getExtension(task);
        final var eventType = getEventType(task);

        try {

            final var easyExtension = easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(extension.getRepository().getCode(), extension.getId());

            final var binding = new ApplicationContextAwareBinding(Registry.getCoreApplicationContext());
            binding.setVariable("spring", Registry.getCoreApplicationContext());

            // examples to retrieve the springWebContext in EasyBeans.groovy
            //   springWeb['/occ']
            //   springWeb['/occ/springmvc-v2']

            // LoadBeansService is a groovy class which is not visible here
            var shell = new GroovyShell();
            shell.setVariable("loadBeansService", Registry.getCoreApplicationContext().getBean("loadBeansService"));
            binding.setVariable("springWeb", shell.evaluate("loadBeansService.springWebContexts"));

            binding.setVariable("extension", easyExtension);
            binding.setVariable("logger", LoggerFactory.getLogger("easy." + extension.getId()));

            final var engine = buildGroovyEngine(extension, eventType);
            engine.run(EASY_BEANS_GROOVY, binding);

            final var end = Instant.now();
            final var timeElapsed = Duration.between(start, end);
            LOG.debug("Easy Extension {} beans loaded in {} ms", extension.getName(), timeElapsed.toMillis());

        } catch (final Exception exception) {
            LOG.debug("Load beans for Easy Extension '{}' failed.", extension.getName());
            throw new EasyExtensionTaskProcessingException(exception.getMessage(), exception);
        }

    }

    /**
     * Sets easyExtension Service
     *
     * @param easyExtensionService the easy extension service
     */
    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyClassesRegistry(EasyClassesRegistry easyClassesRegistry) {
        this.easyClassesRegistry = easyClassesRegistry;
    }

}
