package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Optional;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.DEFAULT_GROOVY_MAIN_SRC;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GENERATED_SRC_PREFIX;

public class EasyExtensionLoadModelClassesTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadModelClassesTaskProcessor.class);

    private EasyClassesRegistry easyClassesRegistry;

    @Override
    protected void processTask(EasyExtensionTaskModel task) {

        final var extension = getExtension(task);
        final var repository = getRepository(task);
        LOG.info("Executing load model classes task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());

        final var baseModelClassesDirectory = Path.of(
                getExtensionDirectory(task),
                Optional.of(String.format(GENERATED_SRC_PREFIX, extension.getGroovyMainPath())).orElse(DEFAULT_GROOVY_MAIN_SRC)).toFile();

        if (baseModelClassesDirectory.exists()) {

            LOG.info("loading groovy classes from directory '{}' ", baseModelClassesDirectory.getAbsolutePath());

            try {

                easyClassesRegistry.getGroovyClassLoader().addURL(baseModelClassesDirectory.toURI().toURL());

                // REVIEWME: traversing the model directory
                // we are assuming here each Groovy files contains a class with same name of file

                var baseModelPath = baseModelClassesDirectory.toPath();

                Files.walkFileTree(baseModelPath, new SimpleFileVisitor<>() {
                    @Override
                    public @NonNull FileVisitResult visitFile(@NonNull Path file, @NonNull BasicFileAttributes attrs) {
                    if (!Files.isDirectory(file) && file.toFile().getName().endsWith(".groovy")) {
                        var relativePath = baseModelPath.relativize(file);
                        var className = relativePath.toString().replace(File.separatorChar,'.');
                        className = className.substring(0,className.indexOf(".groovy"));
                        try {
                            easyClassesRegistry.getGroovyClassLoader().loadClass(className);
                        } catch (ClassNotFoundException ex) {
                            throw new EasyExtensionTaskProcessingException("Failed to compile Groovy class(es).", ex);
                        }
                    }
                    return FileVisitResult.CONTINUE;
                    }
                });

            } catch (MalformedURLException exception) {
                throw new EasyExtensionTaskProcessingException("Malformed url of classes");
            } catch (MultipleCompilationErrorsException exception) {
                throw new EasyExtensionTaskProcessingException("Failed to compile Groovy class(es).", exception);
            } catch (IOException e) {
                throw new EasyExtensionTaskProcessingException(e.getMessage(),e);
            }

        } else {
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("No model classes directory found. Ignoring loading of model classes for extension '%s' of repository '%s'. Skipping ...", extension.getId(), repository.getCode()));
            LOG.info("No model classes directory found. Ignoring loading of model classes for extension {}.", extension.getName());
        }
        LOG.info("Executed load model classes task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());

    }

    public void setEasyClassesRegistry(EasyClassesRegistry easyClassesRegistry) {
        this.easyClassesRegistry = easyClassesRegistry;
    }

}
