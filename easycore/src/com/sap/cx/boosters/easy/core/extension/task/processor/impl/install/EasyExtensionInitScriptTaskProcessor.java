/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.core.Registry;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
import groovy.util.ResourceException;
import groovy.util.ScriptException;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} to execute the init
 * groovy script (Init.groovy) for the extension.
 */
public class EasyExtensionInitScriptTaskProcessor extends AbstractEasyExtensionGroovyTaskProcessor {

    /**
     * The logger constant for {@link EasyExtensionInitScriptTaskProcessor}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionInitScriptTaskProcessor.class);

    private final Map<String, GroovyScriptEngine> groovyScriptEngineCache = new ConcurrentHashMap<>();

    @Override
    public void processTask(EasyExtensionTaskModel task) {
        EasyExtensionModel extension = getExtension(task);
        EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing init script task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing init script task for easy extension '%s' and repository '%s'.", extension.getId(), repository.getCode()));

        final String initRelativeFilePath = extension.getInit();
        if (StringUtils.isEmpty(initRelativeFilePath)) {
            LOG.debug("There is no init script configured to execute for extension '{}'", extension.getId());
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Init script is not configured for extension '%s' of repository '%s'. Skipping ...", extension.getId(), repository.getCode()));
            return;
        }

        final var initFile = Path.of(this.getGroovySrcExtensionPath(extension, getEventType(task)), initRelativeFilePath).toFile();
        if (!initFile.exists()) {
            LOG.info("Init script is not available in the extension '{}'. Skipping...", extension.getName());
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Init script is not available in the extension '%s' of repository '%s'. Skipping ...", extension.getId(), repository.getCode()));
        } else {
            LOG.debug("Initializing Easy Extension {} ...", extension.getName());
            final var start = Instant.now();
            try {

                String extensionPath = this.getGroovySrcExtensionPath(extension, getEventType(task));
                GroovyScriptEngine engine;
                if(groovyScriptEngineCache.containsKey(extension.getId())) {
                    engine = groovyScriptEngineCache.get(extension.getId());
                    LOG.info("EasyExtensionInitScriptTaskProcessor - Reusing GroovyScriptEngine for path: {}", extensionPath);
                }
                else {
                    engine = new GroovyScriptEngine(extensionPath);
                    groovyScriptEngineCache.put(extension.getId(), engine);
                    LOG.info("EasyExtensionInitScriptTaskProcessor - Creating GroovyScriptEngine for path: {}", extensionPath);
                }
                final var binding = new Binding();
                binding.setVariable("spring", Registry.getApplicationContext());

                engine.run(initRelativeFilePath, binding);

                final var end = Instant.now();
                final var timeElapsed = Duration.between(start, end);
                LOG.debug("Easy Extension {} initialized in {} ms", extension.getId(), timeElapsed.toMillis());
            } catch (ScriptException | ResourceException | IOException exception) {
                throw new EasyExtensionTaskProcessingException("Failed to execute Init script.", exception);
            }
        }
        LOG.info("Executed init script task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
    }

}
