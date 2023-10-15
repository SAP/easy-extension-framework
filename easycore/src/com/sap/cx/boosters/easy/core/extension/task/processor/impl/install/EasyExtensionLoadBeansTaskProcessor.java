/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.spring.HybrisContextLoaderListener;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Stream;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_BEANS_GROOVY;
import static org.springframework.util.ReflectionUtils.findField;
import static org.springframework.util.ReflectionUtils.makeAccessible;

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
     * The instance of {@link ConfigurationService}
     */
    private ConfigurationService configurationService;

    @Override
    public void processTask(EasyExtensionTaskModel task) {
        EasyExtensionModel extension = getExtension(task);
        EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing load beans task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing load beans task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));

        try {
            var contexts = getContexts();
            if (MapUtils.isEmpty(getContexts())) {
                LOG.info("No web application context found. Loading easy beans in core context ...");
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), "No web application context found. Loading easy beans in core context ...");
                loadBeans(task, Registry.getCoreApplicationContext());
            } else {
                for (final Map.Entry<ClassLoader, WebApplicationContext> context : contexts.entrySet()) {
                    final ApplicationContext applicationContext = context.getValue();

                    final String applicationName = applicationContext.getApplicationName();
                    if (isApplicationIncluded(applicationName)) {
                        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Loading beans for application '%s'", applicationName));
                        this.loadBeans(task, applicationContext);
                        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Loaded beans for application '%s'", applicationName));
                    }
                }
            }
        } catch (MultipleCompilationErrorsException exception) {
            LOG.error("Groovy compilation error occurred while loading beans for easy extension '{}'", extension.getId(), exception);
            throw new EasyExtensionTaskProcessingException("Groovy compilation error occurred", exception);
        }
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executed load beans task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));

        LOG.info("Executed load beans task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
    }


    /**
     * Validates if the (EasyBeans.groovy) file exists and performs its load operation for the application context
     *
     * @param task               the easy extension task
     * @param applicationContext the application context to which the easy beans to be loaded
     */
    private void loadBeans(final EasyExtensionTaskModel task, final ApplicationContext applicationContext) {
        EasyExtensionModel extension = getExtension(task);
        EasyEventTypeEnum eventType = getEventType(task);
        if (!Files.exists(Path.of(getGroovySrcExtensionPath(extension, eventType), EASY_BEANS_GROOVY))) {
            LOG.debug("Loading beans for Easy Extension '{}' skipped. File '{}' is missing in directory: {}", extension.getId(), EASY_BEANS_GROOVY, getGroovySrcExtensionPath(extension, eventType));
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Loading beans for Easy Extension '%s' skipped. File '%s' is missing in directory: %s", extension.getId(), EASY_BEANS_GROOVY, getGroovySrcExtensionPath(extension, eventType)));
            return;
        }

        LOG.debug("Loading beans for web application {} and Easy Extension {}...", applicationContext.getApplicationName(), extension.getName());

        this.loadBeansWithGroovyEngine(task, applicationContext);
    }

    /**
     * Performs its load operation easy beans in the application context
     *
     * @param task               the easy extension task
     * @param applicationContext the application context to which the easy beans to be loaded
     */
    private void loadBeansWithGroovyEngine(final EasyExtensionTaskModel task, final ApplicationContext applicationContext) {
        final var start = Instant.now();
        final GroovyScriptEngine engine;
        EasyExtensionModel extension = getExtension(task);
        EasyEventTypeEnum eventType = getEventType(task);
        try {
            final var binding = new Binding();
            binding.setVariable("spring", applicationContext);

            engine = new GroovyScriptEngine(getGroovySrcExtensionPath(extension, eventType));
            engine.loadScriptByName(EASY_BEANS_GROOVY);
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
     * Retrieves the list of web application context from the context loader
     *
     * @return the map of web application contexts
     */
    private Map<ClassLoader, WebApplicationContext> getContexts() {
        try {
            final var field = findField(ContextLoader.class, "currentContextPerThread");
            if (null != field) {
                makeAccessible(field);
                return (Map<ClassLoader, WebApplicationContext>) field.get(HybrisContextLoaderListener.class);
            }
        } catch (IllegalAccessException exception) {
            throw new EasyExtensionTaskProcessingException(exception.getMessage(), exception);
        }
        return Collections.emptyMap();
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
     * Sets configuration service.
     *
     * @param configurationService the configuration service
     */
    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}
