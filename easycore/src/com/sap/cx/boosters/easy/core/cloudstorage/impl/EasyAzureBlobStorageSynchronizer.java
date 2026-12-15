package com.sap.cx.boosters.easy.core.cloudstorage.impl;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobItem;
import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class EasyAzureBlobStorageSynchronizer implements CloudStorageSynchronizer {

    private static final Logger LOG = LoggerFactory.getLogger(EasyAzureBlobStorageSynchronizer.class);

    private ConfigurationService configurationService;

    @Override
    public void synchronizeToBlobStorage(final File source) {
        final var containerClient = getContainerClient();
        uploadDirectory(containerClient, source.getAbsolutePath(), source.getAbsolutePath());
    }

    private static void uploadDirectory(final BlobContainerClient containerClient, final String directory, final String baseDirectory) {
        final String prefix = Paths.get(baseDirectory).toAbsolutePath().normalize().relativize(
                Paths.get(directory).toAbsolutePath().normalize()
        ).toString().replace(File.separatorChar, '/');

        // Download existing blobs to a temp directory on disk before replacing them.
        // This avoids loading potentially large extension files into heap memory.
        Path backupDir = null;
        boolean hadExistingBlobs = false;

        try {
            backupDir = Files.createTempDirectory("easy-blob-backup-");

            // Step 1: Download existing blobs to temp directory
            for (final BlobItem blobItem : containerClient.listBlobsByHierarchy(prefix)) {
                hadExistingBlobs = true;
                final BlobClient blobClient = containerClient.getBlobClient(blobItem.getName());
                if (blobClient.exists()) {
                    final Path backupFile = backupDir.resolve(blobItem.getName().replace('/', File.separatorChar));
                    Files.createDirectories(backupFile.getParent());
                    try (FileOutputStream fos = new FileOutputStream(backupFile.toFile())) {
                        blobClient.downloadStream(fos);
                    }
                }
            }

            // Step 2: Delete existing blobs
            if (hadExistingBlobs) {
                for (final BlobItem blobItem : containerClient.listBlobsByHierarchy(prefix)) {
                    containerClient.getBlobClient(blobItem.getName()).deleteIfExists();
                }
            }

            // Step 3: Upload new directory
            doUploadDirectory(containerClient, directory, baseDirectory);

        } catch (final Exception exception) {
            // Step 4: Restore backup blobs from temp directory if upload fails
            boolean restoreSucceeded = true;
            if (hadExistingBlobs && backupDir != null) {
                try {
                    restoreFromBackupDir(containerClient, backupDir);
                } catch (final Exception restoreEx) {
                    restoreSucceeded = false;
                    LOG.error("Failed to fully restore blobs from backup after upload failure — container may be in an inconsistent state.", restoreEx);
                }
            }
            throw new EasySystemException(
                    restoreSucceeded ? "Failed to upload directory to blob storage." : "Failed to upload directory to blob storage and restore backup — container state may be inconsistent.",
                    exception);
        } finally {
            // Step 5: Clean up temp backup directory
            if (backupDir != null) {
                try {
                    FileUtils.deleteDirectory(backupDir.toFile());
                } catch (final IOException cleanupEx) {
                    LOG.warn("Failed to delete temp blob backup directory: {}", backupDir, cleanupEx);
                }
            }
        }
    }

    private static void restoreFromBackupDir(final BlobContainerClient containerClient, final Path backupDir) throws IOException {
        final List<String> failedBlobs = new ArrayList<>();
        try (java.util.stream.Stream<Path> files = Files.walk(backupDir)) {
            files.filter(Files::isRegularFile).forEach(backupFile -> {
                final String relativePath = backupDir.relativize(backupFile).toString().replace(File.separatorChar, '/');
                final BlobClient blobClient = containerClient.getBlobClient(relativePath);
                try (FileInputStream fis = new FileInputStream(backupFile.toFile())) {
                    blobClient.upload(fis, backupFile.toFile().length(), true);
                } catch (final IOException ex) {
                    LOG.error("Failed to restore blob '{}' from backup.", relativePath, ex);
                    failedBlobs.add(relativePath);
                }
            });
        }
        if (!failedBlobs.isEmpty()) {
            throw new IOException("Blob restore incomplete — " + failedBlobs.size() + " blob(s) could not be restored: " + failedBlobs);
        }
    }

    private static void doUploadDirectory(final BlobContainerClient containerClient, final String directory, final String baseDirectory) throws IOException {
        final File[] filesInDirectory = new File(directory).listFiles();

        if (filesInDirectory != null) {
            for (final File file : filesInDirectory) {
                if (file.isDirectory()) {
                    doUploadDirectory(containerClient, file.getAbsolutePath(), baseDirectory);
                } else {
                    final Path basePath = Paths.get(baseDirectory).toAbsolutePath().normalize();
                    final Path filePath = file.toPath().toAbsolutePath().normalize();
                    final String relativeBlobPath = basePath.relativize(filePath).toString().replace(File.separatorChar, '/');

                    final BlobClient blobClient = containerClient.getBlobClient(relativeBlobPath);

                    try (FileInputStream fis = new FileInputStream(file)) {
                        blobClient.upload(fis, file.length(), true); // overwrite = true
                    }
                }
            }
        }
    }

    @Override
    public void cleanUpEasyBlobContainer() {
        final var container = getContainerClient();
        final boolean status = container.deleteIfExists();

        LOG.info("Deleted the easy container from Azure blob storage? {}", status);
    }

    @Override
    public void synchronizeFromBlobStorage(final File target) {
        final var containerClient = getContainerClient();
        synchronizeFromBlob(containerClient, target.getAbsolutePath());
    }

    private void synchronizeFromBlob(final BlobContainerClient container, final String targetPath) {
        final File targetDir = new File(targetPath);
        final File backupDir = new File(targetPath + "_backup_" + System.currentTimeMillis());

        boolean backupCreated = false;

        try {
            // Step 1: Backup existing directory (if it exists)
            if (targetDir.exists()) {
                FileUtils.copyDirectory(targetDir, backupDir);
                backupCreated = true;

                // Step 2: Delete existing directory
                FileUtils.deleteDirectory(targetDir);
            }

            // Step 3: Perform sync from Blob Storage
            doSynchronizeFromBlob(container, StringUtils.EMPTY, targetPath);

        } catch (final Exception exception) {
            // Step 4: Restore backup if sync failed
            try {
                if (backupCreated) {
                    FileUtils.copyDirectory(backupDir, targetDir);
                }
            } catch (final IOException restoreException) {
                LOG.error("Failed to restore original directory from backup after sync failure.", restoreException);
            }

            throw new EasySystemException("Failed to synchronize from blob and restore original directory.", exception);
        } finally {
            // Step 5: Cleanup backup directory
            if (backupCreated && backupDir.exists()) {
                try {
                    FileUtils.deleteDirectory(backupDir);
                } catch (final IOException cleanupEx) {
                    LOG.warn("Failed to delete temporary backup directory: {}", backupDir.getAbsolutePath(), cleanupEx);
                }
            }
        }
    }

    private void doSynchronizeFromBlob(final BlobContainerClient container, final String prefix, final String targetPath) throws IOException {
        for (final BlobItem blobItem : container.listBlobsByHierarchy(prefix)) {
            final String relativePath = blobItem.getName();
            final File file = Paths.get(targetPath, relativePath).toFile();

            if (Boolean.TRUE.equals(blobItem.isPrefix())) {
                if (!file.exists()) {
                    LOG.debug("Created sub-directory: {}", file.mkdirs());
                }
                doSynchronizeFromBlob(container, blobItem.getName(), targetPath);
            } else {
                final BlobClient blobClient = container.getBlobClient(relativePath);

                // Ensure parent directory exists
                if (!file.getParentFile().exists()) {
                    LOG.debug("Created parent directories: {}", file.getParentFile().mkdirs());
                }

                try (FileOutputStream stream = new FileOutputStream(file)) {
                    blobClient.downloadStream(stream);
                }

                LOG.debug("Downloaded: {}", relativePath);
            }
        }
    }

    private BlobContainerClient getContainerClient() {
        final BlobServiceClient blobServiceClient = new BlobServiceClientBuilder().connectionString(getConnectionString()).buildClient();
        final BlobContainerClient containerClient = blobServiceClient.getBlobContainerClient(computeContainerAddress());
        containerClient.createIfNotExists();
        return containerClient;
    }

    public String computeContainerAddress() {
        final String addressSuffix = "easy";
        final String addressPrefix = getTenantPrefix();

        return toValidContainerName(addressPrefix + "-" + addressSuffix);
    }

    private String toValidContainerName(final String name) {
        // Azure container names must be lowercase alphanumeric and hyphens only.
        // Underscores in tenant IDs (e.g. "my_tenant") become hyphens here.
        // Ensure your tenant IDs do not differ only by underscore vs. hyphen
        // (e.g. "my-tenant" and "my_tenant" would collide into the same container name).
        return name.toLowerCase().replaceAll("[/. !?]", "").replace('_', '-');
    }

    private String getTenantPrefix() {
        return "sys-" + Registry.getCurrentTenantNoFallback().getTenantID().toLowerCase();
    }

    private String getConnectionString() {
        return configurationService.getConfiguration().getString("media.globalSettings.cloudAzureBlobStorageStrategy.connection");
    }

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

}
