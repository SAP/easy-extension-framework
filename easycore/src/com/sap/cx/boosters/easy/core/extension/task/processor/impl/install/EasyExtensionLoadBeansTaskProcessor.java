/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import groovy.lang.Binding;
import groovy.lang.GroovyClassLoader;
import groovy.lang.GroovyShell;
import groovy.lang.MissingPropertyException;
import groovy.util.GroovyScriptEngine;
import groovy.util.ResourceException;
import groovy.util.ScriptException;
import org.apache.commons.lang3.StringUtils;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.codehaus.groovy.control.customizers.ImportCustomizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.stream.Stream;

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

    /**
     * this class defines easyCoreBeans and easyWebBeans methods used in EasyBeans.groovy
     */
    public static final String DSL_STATIC_IMPORT = "com.sap.cx.boosters.easy.core.spring.beans.reader.impl.DSLEasyBeanDefinitionReaders";

    /**
     * The instance of {@link ConfigurationService}
     */
    private ConfigurationService configurationService;

    /**
     * The instance of {@link EasyExtensionService}
     */
    private EasyExtensionService easyExtensionService;

    /**
     * shared classloader for Commerce model classes
     */
    private GroovyClassLoader modelsGroovyClassLoader;

    /**
     * Simple extension of groovy.lang.Binding to resolve spring beans names and aliases
     */
    static class ApplicationContextAwareBinding extends Binding {

        private ApplicationContext context;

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

    @PostConstruct
    public void init() {
        final CompilerConfiguration compilerConfig = new CompilerConfiguration();
        // compilerConfig.setClasspath(directory.getAbsolutePath());
        // REVIEWME: this one is required for the groovyEngine that uses this ine as parent classloader
        var importCustomizer = new ImportCustomizer();
        importCustomizer.addStaticStars(DSL_STATIC_IMPORT);
        compilerConfig.addCompilationCustomizers(importCustomizer);
        this.modelsGroovyClassLoader = new GroovyClassLoader(Registry.class.getClassLoader(), compilerConfig);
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
     * @param task               the easy extension task
     */
    private void loadBeans(final EasyExtensionTaskModel task) {
        EasyExtensionModel extension = getExtension(task);
        EasyEventTypeEnum eventType = getEventType(task);
        if (!Files.exists(Path.of(getGroovySrcExtensionPath(extension, eventType), EASY_BEANS_GROOVY))) {
            LOG.debug("Loading beans for Easy Extension '{}' skipped. File '{}' is missing in directory: {}", extension.getId(), EASY_BEANS_GROOVY, getGroovySrcExtensionPath(extension, eventType));
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Loading beans for Easy Extension '%s' skipped. File '%s' is missing in directory: %s", extension.getId(), EASY_BEANS_GROOVY, getGroovySrcExtensionPath(extension, eventType)));
            return;
        }

        LOG.debug("Loading beans for Easy Extension {}...", extension.getName());

        this.loadBeansWithGroovyEngine(task);
    }

    /**
     * Build groovy script engine
     *
     * @param extension
     * @param eventType
     * @return
     * @throws IOException
     * @throws ScriptException
     * @throws ResourceException
     */
    private GroovyScriptEngine buildGroovyEngine(EasyExtensionModel extension, EasyEventTypeEnum eventType) throws IOException, ScriptException, ResourceException {

        final GroovyScriptEngine engine = new GroovyScriptEngine(getGroovySrcExtensionPath(extension, eventType),modelsGroovyClassLoader);

        var importCustomizer = new ImportCustomizer();
        importCustomizer.addStaticStars(DSL_STATIC_IMPORT);
        // importCustomizer.addStaticImport(EasyBeanDefinitionReaderUtil.class.getName(), "easyCoreBeans");
        engine.getConfig().addCompilationCustomizers(importCustomizer);
        engine.loadScriptByName(EASY_BEANS_GROOVY);

        return engine;

    }

    /**
     * Performs its load operation easy beans in the application context
     *
     * @param task               the easy extension task
     */
    private void loadBeansWithGroovyEngine(final EasyExtensionTaskModel task) {

        final var start = Instant.now();

        final var extension = getExtension(task);
        final var eventType = getEventType(task);

        try {

            final var easyExtension = easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(extension.getRepository().getCode(),extension.getId());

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
     * Validates if the application context is included to perform the
     * {@link EasyExtensionTaskProcessor}
     *
     * @param applicationName the name of application
     * @return true if the application is included for
     * {@link EasyExtensionTaskProcessor}
     */
    private boolean isApplicationIncluded(String applicationName) {

        final var easyApplicationContextIncludeEnabled = configurationService.getConfiguration().getBoolean(EasyCoreConstants.CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_ENABLED);

        //if include is not enabled, include all applications
        if (!easyApplicationContextIncludeEnabled) {
            return true;
        }

        //if application in included list, include
        final var easyApplicationContextIncludeList = configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_LIST);

        //if no application name, replace by "default"
        if (StringUtils.isEmpty(applicationName)) {
            applicationName = "default";
        }

        final Stream<String> streamEasyApplicationContextIncludeList = Arrays.stream(easyApplicationContextIncludeList.split(","));
        final String myApplicationName = applicationName;

        return streamEasyApplicationContextIncludeList.anyMatch(name -> name.equals(myApplicationName));
    }

    /**
     * Gets models Groovy classloader
     *
     * @return
     */
    public GroovyClassLoader getModelsGroovyClassLoader() {
        return modelsGroovyClassLoader;
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configuration service
     */
    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    /**
     * Sets easyExtension Service
     *
     * @param easyExtensionService
     */
    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

}
