/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.install;

import com.fasterxml.jackson.databind.type.TypeFactory;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.spring.HybrisContextLoaderListener;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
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
 * The implementation of {@link com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask} to load easy beans
 * (EasyBeans.groovy) for an easy extension
 */
public class EasyExtensionLoadBeansTask extends AbstractEasyExtensionGroovyTask {

    /**
     * The logger constant for {@link EasyExtensionLoadBeansTask}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadBeansTask.class);

    /**
     * The instance of {@link ConfigurationService}
     */
    private ConfigurationService configurationService;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        LOG.info("Executing load beans task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        EasyExtensionTaskResult result = EasyExtensionTaskResult.SUCCESS;
        try {
            var contexts = getContexts();
            for (final Map.Entry<ClassLoader, WebApplicationContext> context : contexts.entrySet()) {
                final ApplicationContext applicationContext = context.getValue();

                final String applicationName = applicationContext.getApplicationName();
                if (isApplicationIncluded(applicationName)) {
                    logMessage(parameters.getLocalEventId(),String.format("Loading beans for application '%s'", applicationName), !parameters.isStartup());
                    EasyExtensionTaskResult resultForContext = loadBeans(easyExtension, applicationContext, parameters.isStartup() || parameters.isReinstall());
                    logMessage(parameters.getLocalEventId(),String.format("Loaded beans for application '%s'", applicationName), !parameters.isStartup());

                    if (result == EasyExtensionTaskResult.SUCCESS) {
                        result = resultForContext;
                    } else {
                        if (resultForContext == EasyExtensionTaskResult.ERROR) {
                            result = resultForContext;
                        }
                    }
                }
            }
        } catch (MultipleCompilationErrorsException exception) {
            LOG.error("Groovy compilation error occurred while loading beans for easy extension '{}'", easyExtension.getId(), exception);
        }
        LOG.info("Executed load beans task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        return result;
    }

    private void logMessage(String eventId, String message, boolean shouldLog){
        if (shouldLog) {
            getEasyEventLogger().logMessage(eventId, getTask(), message);
        }
    }

    @Override
    protected boolean canHandle(EasyExtensionActionParameters parameters) {
        return parameters.isLoadBeansEnabled() || parameters.isStartup() || parameters.isReinstall();
    }

    @Override
    protected EasyEventTask getTask() {
        return EasyEventTask.LOADBEANS;
    }

    /**
     * Validates if the (EasyBeans.groovy) file exists and performs its load operation for the application context
     *
     * @param easyExtension      the easy extension
     * @param applicationContext the application context to which the easy beans to be loaded
     * @return the result of the task
     * @throws EasyCoreException if any error occurs in loading beans
     */
    private EasyExtensionTaskResult loadBeans(final EasyExtension easyExtension, final ApplicationContext applicationContext, boolean reloadInstalled) throws EasyCoreException {
        if (!Files.exists(Path.of(getGroovySrcExtensionPath(easyExtension, reloadInstalled), EASY_BEANS_GROOVY))) {
            LOG.debug("Loading beans for Easy Extension '{}' skipped. File '{}' is missing in directory: {}",
                    easyExtension.getName(), EASY_BEANS_GROOVY, getGroovySrcExtensionPath(easyExtension, reloadInstalled));
            return EasyExtensionTaskResult.SUCCESS;
        }

        LOG.debug("Loading beans for web application {} and Easy Extension {}...", applicationContext.getApplicationName(), easyExtension.getName());

        return loadBeansWithGroovyEngine(easyExtension, applicationContext, reloadInstalled);
    }

    /**
     * Performs its load operation easy beans in the application context
     *
     * @param easyExtension      the easy extension
     * @param applicationContext the application context to which the easy beans to be loaded
     * @return the result of the task
     * @throws EasyCoreException if any error occurs in loading beans
     */
    private EasyExtensionTaskResult loadBeansWithGroovyEngine(final EasyExtension easyExtension, final ApplicationContext applicationContext, boolean reloadInstalled) throws EasyCoreException {
        final var start = Instant.now();
        final GroovyScriptEngine engine;

        try {

            final var binding = new Binding();
            binding.setVariable("spring", applicationContext);

            engine = new GroovyScriptEngine(getGroovySrcExtensionPath(easyExtension, reloadInstalled));
            engine.loadScriptByName(EASY_BEANS_GROOVY);
            engine.run(EASY_BEANS_GROOVY, binding);

            final var end = Instant.now();
            final var timeElapsed = Duration.between(start, end);
            LOG.debug("Easy Extension {} beans loaded in {} ms", easyExtension.getName(), timeElapsed.toMillis());
        } catch (final Exception exception) {
            LOG.debug("Load beans for Easy Extension '{}' failed.", easyExtension.getName());
            throw new EasyCoreException(exception.getMessage(), exception);
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    /**
     * Retrieves the list of web application context from the context loader
     *
     * @return the map of web application contexts
     * @throws EasyCoreException if an error occurs while retrieving the web application contexts
     */
    private Map<ClassLoader, WebApplicationContext> getContexts() throws EasyCoreException {
        try {
            final var field = findField(ContextLoader.class, "currentContextPerThread");
            if (null != field) {
                makeAccessible(field);
                return (Map<ClassLoader, WebApplicationContext>) field.get(HybrisContextLoaderListener.class);
            }
        } catch (IllegalAccessException exception) {
            throw new EasyCoreException(exception.getMessage(), exception);
        }
        return Collections.emptyMap();
    }

    /**
     * Validates if the application context is included to perform the
     * {@link com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask}
     *
     * @param applicationName the name of application
     * @return true if the application is included for
     * {@link com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask}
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
