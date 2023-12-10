package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.install.EasyExtensionLoadBeansTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import org.codehaus.groovy.control.CompilationFailedException;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.DEFAULT_GROOVY_MAIN_SRC;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GENERATED_SRC_PREFIX;

public class EasyExtensionLoadModelClassesTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadModelClassesTaskProcessor.class);

    private EasyExtensionLoadBeansTaskProcessor easyExtensionLoadBeansTaskProcessor;

    private EasyTypesRegistry easyTypesRegistry;

    @Override
    protected void processTask(EasyExtensionTaskModel task) {

        final var extension = getExtension(task);
        final var repository = getRepository(task);
        LOG.info("Executing load model classes task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());

        final var baseModelClassesDirectory = Path.of(
                getExtensionDirectory(task),
                Optional.ofNullable(String.format(GENERATED_SRC_PREFIX, extension.getGroovyMainPath())).orElse(DEFAULT_GROOVY_MAIN_SRC)).toFile();

        if (baseModelClassesDirectory.exists()) {
            LOG.info("loading groovy classes from directory '{}' ", baseModelClassesDirectory.getAbsolutePath());
            easyExtensionLoadBeansTaskProcessor.getModelsGroovyClassLoader().addClasspath(baseModelClassesDirectory.getAbsolutePath());
            loadModelsFromDirectory(baseModelClassesDirectory);
        } else {
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("No model classes directory found. Ignoring loading of model classes for extension '%s' of repository '%s'. Skipping ...", extension.getId(), repository.getCode()));
            LOG.info("No model classes directory found. Ignoring loading of model classes for extension {}.", extension.getName());
        }
        LOG.info("Executed load model classes task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());

    }

    private void loadModelsFromDirectory(File directory) {

        try {
            Files.walk(Path.of(directory.toURI())).forEach(path -> {
                try {
                    if (path.toFile().isFile() && path.toFile().getName().endsWith(".groovy")) {
                        final Class clazz = easyExtensionLoadBeansTaskProcessor.getModelsGroovyClassLoader().parseClass(path.toFile());
                        easyTypesRegistry.registerClass(clazz);
                    }
                } catch (IOException | CompilationFailedException e) {
                    throw new EasyExtensionTaskProcessingException(String.format("Can't parse model class %s", path),e);
                }
            });
        } catch (IOException e) {
            throw new EasyExtensionTaskProcessingException("Couldn't load model classes from easy extension",e);
        }

    }

    public void setEasyExtensionLoadBeansTaskProcessor(EasyExtensionLoadBeansTaskProcessor easyExtensionLoadBeansTaskProcessor) {
        this.easyExtensionLoadBeansTaskProcessor = easyExtensionLoadBeansTaskProcessor;
    }

    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }

}
