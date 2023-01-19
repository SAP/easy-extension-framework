/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.install;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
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
 * The type Easy extension load beans task.
 */
public class EasyExtensionLoadBeansTask extends AbstractEasyExtensionGroovyTask {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadBeansTask.class);

    private ConfigurationService configurationService;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        EasyExtensionTaskResult result = EasyExtensionTaskResult.SUCCESS;
        if (parameters.isLoadBeansEnabled()) {
            try {
                var contexts = getContexts();
                for (final Map.Entry<ClassLoader, WebApplicationContext> context : contexts.entrySet()) {
                    final ApplicationContext applicationContext = context.getValue();

                    final String applicationName = applicationContext.getApplicationName();
                    if (isApplicationIncluded(applicationName)) {
                        EasyExtensionTaskResult resultForContext = loadBeans(easyExtension, applicationContext);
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
                throw new EasyCoreException(exception.getMessage(), exception);
            }
        } else {
            LOG.debug("Reload parameters disabled beans loading for easy extension : {}", easyExtension.getId());
        }
        return result;
    }

    private EasyExtensionTaskResult loadBeans(final EasyExtension easyExtension, final ApplicationContext applicationContext) throws EasyCoreException {
        if (!Files.exists(Path.of(getGroovySrcExtensionPath(easyExtension), EASY_BEANS_GROOVY))) {
            LOG.debug("Loading beans for Easy Extension '{}' skipped. File '{}' is missing in directory: {}",
                    easyExtension.getName(), EASY_BEANS_GROOVY, getGroovySrcExtensionPath(easyExtension));
            return EasyExtensionTaskResult.SUCCESS;
        }

        LOG.debug("Loading beans for web application {} and Easy Extension {}...", applicationContext.getApplicationName(), easyExtension.getName());

        return loadBeansWithGroovyEngine(easyExtension, applicationContext);
    }

    private EasyExtensionTaskResult loadBeansWithGroovyEngine(final EasyExtension easyExtension, final ApplicationContext applicationContext) throws EasyCoreException {
        final var start = Instant.now();
        final GroovyScriptEngine engine;

        try {

            final var binding = new Binding();
            binding.setVariable("spring", applicationContext);

            engine = new GroovyScriptEngine(getGroovySrcExtensionPath(easyExtension));
            engine.loadScriptByName(EASY_BEANS_GROOVY);
            engine.run(EASY_BEANS_GROOVY, binding);

            final var end = Instant.now();
            final var timeElapsed = Duration.between(start, end);
            LOG.debug("Easy Extension {} beans loaded in {} ms", easyExtension.getName(), timeElapsed.toMillis());
        } catch (final Exception exception) {
            LOG.error("Load beans for Easy Extension '{}' failed.", easyExtension.getName(), exception);
            throw new EasyCoreException(exception.getMessage(), exception);
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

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
