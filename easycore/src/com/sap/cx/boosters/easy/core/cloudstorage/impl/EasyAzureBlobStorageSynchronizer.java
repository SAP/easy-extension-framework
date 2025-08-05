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
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class EasyAzureBlobStorageSynchronizer implements CloudStorageSynchronizer {

    private static final Logger LOG = LoggerFactory.getLogger(EasyAzureBlobStorageSynchronizer.class);

    private ConfigurationService configurationService;

    @Override
    public void synchronizeToBlobStorage(File source) {
        var containerClient = getContainerClient();
        uploadDirectory(containerClient, source.getAbsolutePath(), source.getAbsolutePath());
    }

    private static void uploadDirectory(BlobContainerClient containerClient, String directory, String baseDirectory) {
        String prefix = Paths.get(baseDirectory).toAbsolutePath().normalize().relativize(
                Paths.get(directory).toAbsolutePath().normalize()
        ).toString().replace(File.separatorChar, '/');

        // Backup existing blobs
        Map<String, byte[]> backupBlobs = new HashMap<>();
        boolean hadExistingBlobs = false;

        try {
            // Step 1: Find and back up existing blobs
            for (BlobItem blobItem : containerClient.listBlobsByHierarchy(prefix)) {
                hadExistingBlobs = true;
                BlobClient blobClient = containerClient.getBlobClient(blobItem.getName());
                if(blobClient.exists()) {
                    try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                        try (InputStream inputStream = blobClient.openInputStream()) {
                            inputStream.transferTo(outputStream);
                        }
                        backupBlobs.put(blobItem.getName(), outputStream.toByteArray());
                    }
                }
            }

            // Step 2: Delete existing blobs
            for (String blobName : backupBlobs.keySet()) {
                containerClient.getBlobClient(blobName).delete();
            }

            // Step 3: Upload new directory
            doUploadDirectory(containerClient, directory, baseDirectory);

        } catch (Exception e) {
            // Step 4: Restore backup blobs if upload fails
            if (hadExistingBlobs) {
                for (Map.Entry<String, byte[]> entry : backupBlobs.entrySet()) {
                    BlobClient blobClient = containerClient.getBlobClient(entry.getKey());
                    byte[] data = entry.getValue();
                    try (ByteArrayInputStream inputStream = new ByteArrayInputStream(data)) {
                        blobClient.upload(inputStream, data.length, true);
                    } catch (IOException ioException) {
                        // Log error, cannot restore
                    }
                }
            }
            throw new EasySystemException("Failed to upload directory and restore existing blobs.", e);
        }
    }

    private static void doUploadDirectory(BlobContainerClient containerClient, String directory, String baseDirectory) throws IOException {
        File[] filesInDirectory = new File(directory).listFiles();

        if (filesInDirectory != null) {
            for (File file : filesInDirectory) {
                if (file.isDirectory()) {
                    doUploadDirectory(containerClient, file.getAbsolutePath(), baseDirectory);
                } else {
                    Path basePath = Paths.get(baseDirectory).toAbsolutePath().normalize();
                    Path filePath = file.toPath().toAbsolutePath().normalize();
                    String relativeBlobPath = basePath.relativize(filePath).toString().replace(File.separatorChar, '/');

                    BlobClient blobClient = containerClient.getBlobClient(relativeBlobPath);

                    try (FileInputStream fis = new FileInputStream(file)) {
                        blobClient.upload(fis, file.length(), true); // overwrite = true
                    }
                }
            }
        }
    }

    @Override
    public void cleanUpEasyBlobContainer() {
        var container = getContainerClient();
        boolean status = container.deleteIfExists();
        container.listBlobs().forEach(blob -> {

        });
        LOG.info("Deleted the easy container from Azure blob storage? {}", status);
    }

    @Override
    public void synchronizeFromBlobStorage(File target) {
        try {
            var containerClient = getContainerClient();

            synchronizeFromBlob(containerClient, target.getAbsolutePath());

        } catch (Exception e) {
            LOG.error("Synchronization failed from Azure blob storage for easy extensions...", e);
        }
    }

    private void synchronizeFromBlob(BlobContainerClient container, String targetPath) {
        File targetDir = new File(targetPath);
        File backupDir = new File(targetPath + "_backup_" + System.currentTimeMillis());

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

        } catch (Exception e) {
            // Step 4: Restore backup if sync failed
            try {
                if (backupCreated) {
                    FileUtils.copyDirectory(backupDir, targetDir);
                }
            } catch (IOException restoreException) {
                LOG.error("Failed to restore original directory from backup after sync failure.", restoreException);
            }

            throw new EasySystemException("Failed to synchronize from blob and restore original directory.", e);
        } finally {
            // Step 5: Cleanup backup directory
            if (backupCreated && backupDir.exists()) {
                try {
                    FileUtils.deleteDirectory(backupDir);
                } catch (IOException cleanupEx) {
                    LOG.warn("Failed to delete temporary backup directory: {}", backupDir.getAbsolutePath(), cleanupEx);
                }
            }
        }
    }

    private void doSynchronizeFromBlob(BlobContainerClient container, String prefix, String targetPath) throws IOException {
        for (BlobItem blobItem : container.listBlobsByHierarchy(prefix)) {
            String relativePath = blobItem.getName();
            File file = Paths.get(targetPath, relativePath).toFile();

            if (Boolean.TRUE.equals(blobItem.isPrefix())) {
                if (!file.exists()) {
                    LOG.debug("Created sub-directory: {}", file.mkdirs());
                }
                doSynchronizeFromBlob(container, blobItem.getName(), targetPath);
            } else {
                BlobClient blobClient = container.getBlobClient(relativePath);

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
        BlobServiceClient blobServiceClient = new BlobServiceClientBuilder().connectionString(getConnectionString()).buildClient();
        BlobContainerClient containerClient = blobServiceClient.getBlobContainerClient(computeContainerAddress());
        containerClient.createIfNotExists();
        return containerClient;
    }

    public String computeContainerAddress() {
        final String addressSuffix = "easy";
        final String addressPrefix = getTenantPrefix();

        return toValidContainerName(addressPrefix + "-" + addressSuffix);
    }

    private String toValidContainerName(final String name) {
        return name.toLowerCase().replaceAll("[/. !?]", "").replace('_', '-');
    }

    private String getTenantPrefix() {
        return "sys-" + Registry.getCurrentTenantNoFallback().getTenantID().toLowerCase();
    }

    private String getConnectionString() {
        return configurationService.getConfiguration().getString("media.globalSettings.cloudAzureBlobStorageStrategy.connection");
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

}
