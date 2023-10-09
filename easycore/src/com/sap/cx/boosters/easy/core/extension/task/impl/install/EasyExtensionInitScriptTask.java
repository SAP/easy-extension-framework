/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.install;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.core.Registry;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

/**
 * The implementation of {@link com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask} to execute the init
 * groovy script (Init.groovy) for the extension.
 */
public class EasyExtensionInitScriptTask extends AbstractEasyExtensionGroovyTask {

    /**
     * The logger constant for {@link EasyExtensionInitScriptTask}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionInitScriptTask.class);

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension,
                                               EasyExtensionActionParameters parameters) throws EasyCoreException {
        LOG.info("Executing init script task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        final String initRelativeFilePath = easyExtension.getInit();
        if (StringUtils.isEmpty(initRelativeFilePath)) {
            LOG.debug("There is no init script configured to execute for extension '{}'", easyExtension.getId());
            if (!parameters.isStartup()) {
                getEasyEventLogger().logMessage(parameters.getLocalEventId(), getTask(), String.format("Init script is not available in extension '%s' of repository '%s'. Skipping ...", easyExtension.getId(),
                        easyExtension.getRepoCode()));
            }
            return EasyExtensionTaskResult.SUCCESS;
        }

        final var initFile =
                Path.of(this.getGroovySrcExtensionPath(easyExtension, parameters.isStartup() || parameters.isReinstall()), initRelativeFilePath).toFile();
        if (!initFile.exists()) {
            LOG.info("Init script is not configured for extension '{}'. Skipping...", easyExtension.getName());
            if (!parameters.isStartup()) {
                getEasyEventLogger().logMessage(parameters.getLocalEventId(), getTask(), String.format("Init script is not available in extension '%s' of repository '%s'. Skipping ...", easyExtension.getId(),
                        easyExtension.getRepoCode()));
            }
        }else {
            LOG.info("Initializing Easy Extension {} ...", easyExtension.getName());
            final var start = Instant.now();

            try {
                var engine = new GroovyScriptEngine(this.getGroovySrcExtensionPath(easyExtension, parameters.isStartup() || parameters.isReinstall()));

                final var binding = new Binding();
                binding.setVariable("spring", Registry.getApplicationContext());

                engine.run(initRelativeFilePath, binding);

                final var end = Instant.now();
                final var timeElapsed = Duration.between(start, end);
                LOG.debug("Easy Extension {} initialized in {} ms", easyExtension.getName(), timeElapsed.toMillis());
            } catch (final Exception exception) {
                LOG.error("Failed to execute Init script for Easy Extension {}", easyExtension.getName(), exception);
                throw new EasyCoreException(exception.getMessage(), exception);
            }
        }
        LOG.info("Executed init script task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        return EasyExtensionTaskResult.SUCCESS;
    }

    @Override
    public boolean canHandle(EasyExtensionActionParameters parameters) {
        return parameters.isInitScriptEnabled() || parameters.isStartup();
    }

    @Override
    public EasyEventTask getTask() {
        return EasyEventTask.INITSCRIPT;
    }
}
