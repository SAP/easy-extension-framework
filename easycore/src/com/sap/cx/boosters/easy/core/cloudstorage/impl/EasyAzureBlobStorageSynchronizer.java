package com.sap.cx.boosters.easy.core.cloudstorage.impl;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobItem;
import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

public class EasyAzureBlobStorageSynchronizer implements CloudStorageSynchronizer {

    private static final Logger LOG = LoggerFactory.getLogger(EasyAzureBlobStorageSynchronizer.class);

    private ConfigurationService configurationService;

    @Override
    public void synchronizeToBlobStorage(File source) {
        try {
            var containerClient = getContainerClient();

            uploadDirectory(containerClient, source.getAbsolutePath(), source.getAbsolutePath());

        } catch (IOException e) {
            LOG.error("Synchronization to Azure blob storage failed for easy extensions...", e);
        }
    }

    private static void uploadDirectory(BlobContainerClient containerClient, String directory, String baseDirectory) throws IOException {
        File[] filesInDirectory = new File(directory).listFiles();

        if (filesInDirectory != null) {
            for (File file : filesInDirectory) {
                if (file.isDirectory()) {
                    uploadDirectory(containerClient, file.getAbsolutePath(), baseDirectory);
                } else {
                    // Get a relative path of the file
                    Path basePath = Paths.get(baseDirectory).toAbsolutePath().normalize();
                    Path filePath = file.toPath().toAbsolutePath().normalize();
                    String relativeBlobPath = basePath.relativize(filePath).toString().replace(File.separatorChar, '/');

                    BlobClient blobClient = containerClient.getBlobClient(relativeBlobPath);

                    if (!blobClient.exists()) {
                        try (FileInputStream fis = new FileInputStream(file)) {
                            blobClient.upload(fis, file.length());
                        }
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

            synchronizeFromBlob(containerClient, StringUtils.EMPTY, target.getAbsolutePath());

        } catch (Exception e) {
            LOG.error("Synchronization failed from Azure blob storage for easy extensions...", e);
        }
    }

    private void synchronizeFromBlob(BlobContainerClient container, String prefix, String targetPath) throws IOException {
        for (BlobItem blobItem : container.listBlobsByHierarchy(prefix)) {
            String relativePath = blobItem.getName();
            File file = Paths.get(targetPath, relativePath).toFile();

            if (BooleanUtils.isTrue(blobItem.isPrefix())) {
                if (!file.exists()) {
                    LOG.debug("Created sub-directories? {}", file.mkdirs());
                }
                synchronizeFromBlob(container, blobItem.getName(), targetPath);
            } else {
                BlobClient blobClient = container.getBlobClient(relativePath);

                // Ensure parent directory exists
                if (!file.getParentFile().exists()) {
                    LOG.debug("Created directories? {}", file.getParentFile().mkdirs());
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
