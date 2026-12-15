/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} to copy the easy
 * extension from one directory to another
 */
public class EasyExtensionCopyTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionCopyTaskProcessor.class);

    static final String SLOT_READY_SENTINEL = ".slot-ready";

    @Override
    protected void processTask(final EasyExtensionTaskModel task) {
        final EasyExtensionModel extension = getExtension(task);
        final EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing extension copy task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing extension copy task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        // Startup reinstall events reload beans/scripts from files already on disk — there is no
        // source repository directory to copy from, so the copy step is intentionally skipped.
        if (Boolean.TRUE.equals(task.getLocalEvent().getGlobalEvent().getStartup())) {
            final String targetDir = getEasyHelper().getInstallationDirectory(extension);
            final File sentinelFile = new File(targetDir, SLOT_READY_SENTINEL);
            if (!sentinelFile.exists()) {
                // Sentinel absent: either a legacy install (pre-sentinel) or a partially written slot.
                // Log a warning so operators can detect corruption, but allow the reload to proceed
                // for backwards compatibility with extensions installed before this sentinel was introduced.
                LOG.warn("Extension '{}': startup reinstall proceeding without '{}' sentinel in '{}' — slot may be from a legacy install or may be incomplete.",
                        extension.getId(), SLOT_READY_SENTINEL, targetDir);
            } else {
                LOG.debug("Skipping copy task for startup reinstall of extension '{}' — sentinel present, files are intact.", extension.getId());
            }
            return;
        }
        try {
            final File sourceDirectory = Path.of(getEasyHelper().getRepositoryDirectory(extension)).toFile();
            if (!sourceDirectory.exists()) {
                throw new EasySystemException("easy extension is not available in repository directory.");
            }
            final File targetDirectory = Path.of(getEasyHelper().getAvailableVersionDirectory(extension)).toFile();
            // When currentPhase is null (legacy/partially-migrated) and the available slot already exists,
            // a prior install failed mid-way. Delete the stale slot here — once, before the copy — so the
            // new install starts clean. This guard runs only in CopyTask, not on every getAvailableVersionDirectory
            // call, so subsequent pipeline tasks do not accidentally delete the freshly-written slot.
            if (extension.getCurrentPhase() == null && targetDirectory.exists()) {
                LOG.warn("Extension '{}': currentPhase is null but target slot '{}' already exists — possible incomplete prior install. Deleting stale slot before overwrite.",
                        extension.getId(), targetDirectory.getAbsolutePath());
                try {
                    FileUtils.deleteDirectory(targetDirectory);
                } catch (IOException exception) {
                    LOG.error("Extension '{}': failed to delete stale slot '{}' — proceeding, but content may be corrupted.",
                            extension.getId(), targetDirectory.getAbsolutePath(), exception);
                }
            }
            // Copy to a sibling temp directory first so the old slot is never destroyed before the
            // new content is confirmed complete. Only then swap temp into place atomically.
            final File tempDirectory = new File(targetDirectory.getParent(), targetDirectory.getName() + ".tmp");
            if (tempDirectory.exists()) {
                FileUtils.deleteDirectory(tempDirectory);
            }
            tempDirectory.mkdirs();
            if (!tempDirectory.isDirectory()) {
                throw new EasySystemException("Could not create temp directory for easy extension copy.");
            }
            LOG.debug("Copying extension from {} to temp {}", sourceDirectory.getAbsolutePath(), tempDirectory.getAbsolutePath());
            FileUtils.copyDirectory(sourceDirectory, tempDirectory, true);
            // Write sentinel into the temp directory before the atomic move so it is present
            // from the moment the slot becomes visible.
            final File sentinel = new File(tempDirectory, SLOT_READY_SENTINEL);
            if (!sentinel.createNewFile()) {
                throw new EasySystemException("Could not write slot-ready sentinel file for easy extension copy.");
            }
            // Copy confirmed — now swap temp into place. Delete any pre-existing target first:
            // ATOMIC_MOVE cannot replace a non-empty directory on POSIX, and REPLACE_EXISTING
            // replaces the directory entry but leaves orphaned files from a prior partial install.
            if (targetDirectory.exists()) {
                FileUtils.deleteDirectory(targetDirectory);
            }
            try {
                Files.move(tempDirectory.toPath(), targetDirectory.toPath(), StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                // Cross-filesystem fallback: target is already deleted above, so a plain move suffices.
                Files.move(tempDirectory.toPath(), targetDirectory.toPath());
            }
        } catch (IOException exception) {
            throw new EasySystemException("Could not copy extension for installation.", exception);
        }
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executed extension copy task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        LOG.info("Executed extension copy task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
    }

}
