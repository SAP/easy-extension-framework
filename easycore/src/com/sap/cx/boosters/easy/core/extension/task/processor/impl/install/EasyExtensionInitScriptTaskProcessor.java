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
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} to execute the init
 * groovy script (Init.groovy) for the extension.
 */
public class EasyExtensionInitScriptTaskProcessor extends AbstractEasyExtensionGroovyTaskProcessor {

    /**
     * The logger constant for {@link EasyExtensionInitScriptTaskProcessor}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionInitScriptTaskProcessor.class);

    /**
     * Maximum seconds to wait for the init script to complete. 0 means no timeout (legacy behaviour).
     * Configurable via Spring injection so deployments can tune it without code changes.
     */
    private long initScriptTimeoutSeconds = 0;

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

        final boolean startup = Boolean.TRUE.equals(task.getLocalEvent().getGlobalEvent().getStartup());
        final String extensionPath = this.getGroovySrcExtensionPath(extension, getEventType(task), startup);
        final var initFile = Path.of(extensionPath, initRelativeFilePath).toFile();
        if (!initFile.exists()) {
            LOG.info("Init script is not available in the extension '{}'. Skipping...", extension.getName());
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Init script is not available in the extension '%s' of repository '%s'. Skipping ...", extension.getId(), repository.getCode()));
        } else {
            LOG.debug("Initializing Easy Extension {} ...", extension.getName());
            final var start = Instant.now();
            try {
                // Cache key includes the resolved path so it is always valid after a phase flip/flop
                String cacheKey = extension.getId() + "-" + extensionPath;
                GroovyScriptEngine engine;
                if (groovyScriptEngineCache.containsKey(cacheKey)) {
                    engine = groovyScriptEngineCache.get(cacheKey);
                    LOG.info("EasyExtensionInitScriptTaskProcessor - Reusing GroovyScriptEngine for path: {}", extensionPath);
                } else {
                    engine = new GroovyScriptEngine(extensionPath);
                    groovyScriptEngineCache.put(cacheKey, engine);
                    LOG.info("EasyExtensionInitScriptTaskProcessor - Creating GroovyScriptEngine for path: {}", extensionPath);
                }
                final var binding = new Binding();
                binding.setVariable("spring", Registry.getCoreApplicationContext());

                runWithTimeout(engine, initRelativeFilePath, binding, extension.getId());

                final var end = Instant.now();
                final var timeElapsed = Duration.between(start, end);
                LOG.debug("Easy Extension {} initialized in {} ms", extension.getId(), timeElapsed.toMillis());
            } catch (ScriptException | ResourceException | IOException exception) {
                throw new EasyExtensionTaskProcessingException("Failed to execute Init script.", exception);
            }
        }
        LOG.info("Executed init script task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
    }

    /**
     * Runs the init script, enforcing {@link #initScriptTimeoutSeconds} when non-zero.
     * Wraps the script execution in a virtual-thread future so the calling task thread is
     * never blocked indefinitely. On timeout the script thread is interrupted and an
     * {@link EasyExtensionTaskProcessingException} is thrown.
     */
    private void runWithTimeout(GroovyScriptEngine engine, String scriptPath, Binding binding, String extensionId)
            throws ScriptException, ResourceException, IOException {
        if (initScriptTimeoutSeconds <= 0) {
            engine.run(scriptPath, binding);
            return;
        }
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        Future<?> future = executor.submit(() -> {
            try {
                engine.run(scriptPath, binding);
            } catch (ScriptException | ResourceException e) {
                throw new RuntimeException(e);
            }
        });
        executor.shutdown();
        try {
            future.get(initScriptTimeoutSeconds, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new EasyExtensionTaskProcessingException(
                    String.format("Init script for extension '%s' timed out after %d seconds.", extensionId, initScriptTimeoutSeconds), e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException re && re.getCause() != null) {
                cause = re.getCause();
            }
            if (cause instanceof ScriptException se) throw se;
            if (cause instanceof ResourceException re) throw re;
            if (cause instanceof IOException ioe) throw ioe;
            throw new EasyExtensionTaskProcessingException("Init script execution failed.", cause);
        } catch (InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw new EasyExtensionTaskProcessingException("Init script execution interrupted.", e);
        }
    }

    public void setInitScriptTimeoutSeconds(long initScriptTimeoutSeconds) {
        this.initScriptTimeoutSeconds = initScriptTimeoutSeconds;
    }

}
