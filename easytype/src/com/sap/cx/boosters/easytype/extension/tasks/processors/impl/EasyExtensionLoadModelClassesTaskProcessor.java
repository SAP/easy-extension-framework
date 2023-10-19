package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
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

public class EasyExtensionLoadModelClassesTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadModelClassesTaskProcessor.class);
    private static final String DEFAULT_BASE_MODELS_PACKAGE = "com.sap.cx.boosters.easy.extension";

    private static final String BASE_MODELS_PACKAGE_PROPERTY = "easyextension.%s.easy.type.base.models.package";

    private ConfigurationService configurationService;

    private EasyTypesRegistry easyTypesRegistry;

    @Override
    protected void processTask(EasyExtensionTaskModel task) {
        EasyExtensionModel extension = getExtension(task);
        EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing load model classes task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        String packageName = configurationService.getConfiguration().getString(String.format(BASE_MODELS_PACKAGE_PROPERTY, extension.getId()), DEFAULT_BASE_MODELS_PACKAGE);
        File baseModelClassesDirectory = Path.of(getEasyHelper().getInstallationDirectory(extension), extension.getGroovyMainPath(), packageName.replaceAll("[.]", "/")).toFile();
        if (baseModelClassesDirectory.exists()) {
            LOG.info("loading groovy classes from directory '{}' ", baseModelClassesDirectory.getAbsolutePath());
            loadModelsFromDirectory(baseModelClassesDirectory);
        } else {
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("No model classes directory found. Ignoring loading of model classes for extension '%s' of repository '%s'. Skipping ...", extension.getId(), repository.getCode()));
            LOG.info("No model classes directory found. Ignoring loading of model classes for extension {}.", extension.getName());
        }
        LOG.info("Executed load model classes task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
    }

    private void loadModelsFromDirectory(File directory) {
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
            throw new EasyExtensionTaskProcessingException("Couldn't load all model classes from easy extension");
        }
    }

    private void loadModels(File directory, GroovyClassLoader groovyClassLoader, List<File> toRetry) {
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

    private void loadModelFromFile(GroovyClassLoader groovyClassLoader, List<File> toRetry, File file, boolean retry) {
        try {
            Class<?> clazz = groovyClassLoader.parseClass(file);
            easyTypesRegistry.registerClass(clazz);
        } catch (IOException e) {
            LOG.error("Could not load groovy class from file {}", file.getName());
            throw new EasyExtensionTaskProcessingException("Could not load groovy class.", e);
        } catch (MultipleCompilationErrorsException gce) {
            if (retry) {
                toRetry.add(file);
            } else {
                throw new EasyExtensionTaskProcessingException("Failed to compile Groovy class(es).", gce);
            }
        }
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }
}
