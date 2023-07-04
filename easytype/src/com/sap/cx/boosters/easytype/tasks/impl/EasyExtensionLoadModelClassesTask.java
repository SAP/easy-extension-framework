package com.sap.cx.boosters.easytype.tasks.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import groovy.lang.GroovyClassLoader;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class EasyExtensionLoadModelClassesTask extends AbstractEasyExtensionTask {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadModelClassesTask.class);
    private static final String DEFAULT_BASE_MODELS_PACKAGE = "com.sap.cx.boosters.easy.extension";

    private static final String BASE_MODELS_PACKAGE_PROPERTY = "easyextension.%s.easy.type.base.models.package";

    private ConfigurationService configurationService;

    private EasyTypesRegistry easyTypesRegistry;

    @Override
    protected EasyExtensionTaskResult performTask(EasyExtension extension, EasyExtensionActionParameters params) throws EasyCoreException {
        LOG.info("Executing load model classes task for easy extension '{}' and repository '{}'", extension.getId(),
                extension.getRepoCode());
        String packageName = configurationService.getConfiguration().getString(String.format(BASE_MODELS_PACKAGE_PROPERTY, extension.getId()), DEFAULT_BASE_MODELS_PACKAGE);
        File baseModelClassesDirectory = Path.of(easyCoreHelper.getInstallationDirectory(extension), extension.getGroovyMainPath(), packageName.replaceAll("[.]", "/")).toFile();
        if (baseModelClassesDirectory.exists()) {
            LOG.info("loading groovy classes from directory '{}' ", baseModelClassesDirectory.getAbsolutePath());
            loadModelsFromDirectory(baseModelClassesDirectory);
        } else {
            if (!params.isStartup()) {
                getEasyEventLogger().logMessage(params.getLocalEventId(), getTask(), String.format("No model classes directory found. Ignoring loading of model classes for extension '%s' of repository '%s'. Skipping ...", extension.getId(), extension.getRepoCode()));
            }
            LOG.info("No model classes directory found. Ignoring loading of model classes for extension {}.", extension.getName());
        }
        LOG.info("Executed load model classes task for easy extension '{}' and repository '{}'", extension.getId(),
                extension.getRepoCode());
        return EasyExtensionTaskResult.SUCCESS;
    }

    private void loadModelsFromDirectory(File directory) throws EasyCoreException {
        CompilerConfiguration compilerConfig = new CompilerConfiguration();
        compilerConfig.setClasspath(directory.getAbsolutePath());
        GroovyClassLoader groovyClassLoader = new GroovyClassLoader(getClass().getClassLoader(), compilerConfig);
        List<File> toRetry = new ArrayList<>();
        loadModels(directory, groovyClassLoader, toRetry);
        List<File> toRetryAgain = new ArrayList<>();
        for (File file : toRetry) {
            loadModelFromFile(groovyClassLoader, toRetryAgain, file, false);
        }
        if (!toRetryAgain.isEmpty()) {
            throw new EasyCoreException("Couldn't load all model classes from easy extension");
        }
    }

    private void loadModels(File directory, GroovyClassLoader groovyClassLoader, List<File> toRetry) throws EasyCoreException {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    loadModels(file, groovyClassLoader, toRetry);
                } else {
                    loadModelFromFile(groovyClassLoader, toRetry, file, true);
                }
            }
        }
    }

    private void loadModelFromFile(GroovyClassLoader groovyClassLoader, List<File> toRetry, File file, boolean retry) throws EasyCoreException {
        try {
            Class<?> clazz = groovyClassLoader.parseClass(file);
            easyTypesRegistry.registerClass(clazz);
        } catch (IOException e) {
            LOG.error("Could not load groovy class from file {}", file.getName());
            throw new EasyCoreException("Could not load groovy class.", e);
        } catch (MultipleCompilationErrorsException gce) {
            if (retry) {
                toRetry.add(file);
            } else {
                throw new EasySystemException("Failed to compile Groovy class(es).", gce);
            }
        }
    }

    @Override
    protected boolean canHandle(EasyExtensionActionParameters parameters) {
        return !parameters.isUninstall();
    }

    @Override
    protected EasyEventTask getTask() {
        return EasyEventTask.LOADMODELCLASSES;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }
}
