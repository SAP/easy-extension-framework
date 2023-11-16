package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.install.EasyExtensionLoadBeansTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Required;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.DEFAULT_GROOVY_MODELS_SRC;

public class EasyExtensionLoadModelClassesTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadModelClassesTaskProcessor.class);

    // we are not using these properties anymore, we are using a separate folder for models
    // private static final String DEFAULT_BASE_MODELS_PACKAGE = "com.sap.cx.boosters.easy.extension";

    // private static final String BASE_MODELS_PACKAGE_PROPERTY = "easyextension.%s.easy.type.base.models.package";

    private ConfigurationService configurationService;

    private EasyExtensionLoadBeansTaskProcessor easyExtensionLoadBeansTaskProcessor;

    private EasyTypesRegistry easyTypesRegistry;

    @Override
    protected void processTask(EasyExtensionTaskModel task) {

        final var extension = getExtension(task);
        final var repository = getRepository(task);
        LOG.info("Executing load model classes task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());

        // final var packageName = configurationService.getConfiguration().getString(String.format(BASE_MODELS_PACKAGE_PROPERTY, extension.getId()), DEFAULT_BASE_MODELS_PACKAGE);
        // final var baseModelClassesDirectory = Path.of(
        //        getEasyHelper().getInstallationDirectory(extension),
        //        Optional.ofNullable(extension.getGroovyModelsPath()).orElse(DEFAULT_GROOVY_MODELS_SRC),
        //        packageName.replaceAll("[.]", "/")).toFile();

        final var baseModelClassesDirectory = Path.of(
                getEasyHelper().getInstallationDirectory(extension),
                Optional.ofNullable(extension.getGroovyModelsPath()).orElse(DEFAULT_GROOVY_MODELS_SRC)).toFile();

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

        // final var modelsGroovyClassLoader = easyExtensionLoadBeansTaskProcessor.getModelsGroovyClassLoader();

        // final var urls = modelsGroovyClassLoader.getURLs();
        // if (urls == null || urls.length == 0 && !Arrays.asList(urls).contains(directory.getAbsolutePath())) {
        //    modelsGroovyClassLoader.addClasspath(directory.getAbsolutePath());
        // }

        List<File> toRetry = new ArrayList<>();
        loadModels(directory, toRetry);
        List<File> toRetryAgain = new ArrayList<>();
        for (File file : toRetry) {
            loadModelFromFile(toRetryAgain, file, false);
        }

        if (!toRetryAgain.isEmpty()) {
            throw new EasyExtensionTaskProcessingException("Couldn't load all model classes from easy extension");
        }

    }

    private void loadModels(File directory, List<File> toRetry) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    loadModels(file, toRetry);
                } else {
                    loadModelFromFile(toRetry, file, true);
                }
            }
        }
    }

    private void loadModelFromFile(List<File> toRetry, File file, boolean retry) {
        try {
            final var clazz = easyExtensionLoadBeansTaskProcessor.getModelsGroovyClassLoader().parseClass(file);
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

    public void setEasyExtensionLoadBeansTaskProcessor(EasyExtensionLoadBeansTaskProcessor easyExtensionLoadBeansTaskProcessor) {
        this.easyExtensionLoadBeansTaskProcessor = easyExtensionLoadBeansTaskProcessor;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }

}
