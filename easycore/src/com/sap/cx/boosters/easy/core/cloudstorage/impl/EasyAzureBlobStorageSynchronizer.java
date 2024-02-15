package com.sap.cx.boosters.easy.core.cloudstorage.impl;

import com.microsoft.azure.storage.CloudStorageAccount;
import com.microsoft.azure.storage.StorageException;
import com.microsoft.azure.storage.blob.*;
import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import de.hybris.platform.core.Registry;
import de.hybris.platform.media.exceptions.MediaStoreException;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Paths;
import java.security.InvalidKeyException;

public class EasyAzureBlobStorageSynchronizer implements CloudStorageSynchronizer {

    private static final Logger LOG = LoggerFactory.getLogger(EasyAzureBlobStorageSynchronizer.class);

    private ConfigurationService configurationService;

    @Override
    public void synchronizeToBlobStorage(File source) {
        try {
            CloudBlobContainer container = getCloudBlobContainer();

            uploadDirectory(container, source.getAbsolutePath(), source.getAbsolutePath());

        } catch (IOException | URISyntaxException | InvalidKeyException | StorageException e) {
            LOG.error("Synchronization to Azure blob storage failed for easy extensions...", e);
        }
    }

    private static void uploadDirectory(CloudBlobContainer container, String directory, String baseDirectory) throws IOException, StorageException, URISyntaxException {
        File dir = new File(directory);
        File[] filesInDirectory = dir.listFiles();
        if (null != filesInDirectory) {
            for (File file : filesInDirectory) {
                if (file.isDirectory()) {
                    uploadDirectory(container, file.getAbsolutePath(), baseDirectory);
                } else {
                    CloudBlockBlob blob = container.getBlockBlobReference(file.getAbsolutePath().substring(baseDirectory.length() + 1));
                    if (!blob.exists()) {
                        blob.upload(new FileInputStream(file), file.length());
                    }
                }
            }
        }
    }

    @Override
    public void cleanUpEasyBlobContainer(){
        try {
            CloudBlobContainer container = getCloudBlobContainer();
            boolean status = container.deleteIfExists();
            LOG.info("Deleted the easy container from Azure blob storage? {}", status);
        } catch (URISyntaxException | InvalidKeyException | StorageException e) {
            LOG.error("Synchronization to Azure blob storage failed for easy extensions...", e);
        }
    }

    @Override
    public void synchronizeFromBlobStorage(File target) {
        try {
            CloudBlobContainer container = getCloudBlobContainer();

            synchronizeFromBlob(container, StringUtils.EMPTY, target.getAbsolutePath());

        } catch (IOException | URISyntaxException | InvalidKeyException | StorageException e) {
            LOG.error("Synchronization failed from Azure blob storage for easy extensions...", e);
        }
    }

    private void synchronizeFromBlob(CloudBlobContainer container, String prefix, String targetPath) throws URISyntaxException, StorageException, IOException {
        for (ListBlobItem blobItem : container.listBlobs(prefix)) {
            String blobItemPath = blobItem.getUri().getPath();
            String relativePath = blobItemPath.substring(blobItemPath.indexOf(container.getName()) + container.getName().length() + 1);
            File file = Paths.get(targetPath, relativePath).toFile();
            if (blobItem instanceof CloudBlobDirectory directory) {
                String newPrefix = directory.getPrefix();
                if (!file.exists()) {
                    boolean directoriesCreated = file.mkdirs();
                    LOG.debug("Created directories?. {}", directoriesCreated);
                }
                synchronizeFromBlob(container, newPrefix, targetPath);
            } else {
                CloudBlockBlob blob = container.getBlockBlobReference(relativePath);
                boolean directoriesCreated = file.getParentFile().mkdirs();
                LOG.debug("Created directories?. {}", directoriesCreated);
                FileOutputStream stream = new FileOutputStream(file);
                blob.download(stream);
                stream.close();
            }
        }
    }

    private CloudBlobContainer getCloudBlobContainer() throws URISyntaxException, InvalidKeyException, StorageException {
        CloudStorageAccount account = CloudStorageAccount.parse(this.getConnectionString());
        CloudBlobClient blobClient = account.createCloudBlobClient();

        return createContainerIfNecessaryAndGet(blobClient, this.computeContainerAddress());
    }

    private CloudBlobContainer createContainerIfNecessaryAndGet(final CloudBlobClient blobClient,
                                                                final String containerName)
            throws StorageException {

        final CloudBlobContainer container = getContainerReferenceByName(blobClient, containerName);
        if (container.exists()) {
            LoggerFactory.getLogger(this.getClass())
                    .debug("Container '{}' exists already. No need to create it.", containerName);
        } else {
            LoggerFactory.getLogger(this.getClass()).info("Creating container '{}'.", containerName);
            container.create();
        }
        return container;
    }

    private CloudBlobContainer getContainerReferenceByName(final CloudBlobClient blobClient, final String containerName)
            throws StorageException {

        try {
            return blobClient.getContainerReference(containerName);
        } catch (final URISyntaxException e) {
            throw new MediaStoreException("Container name '" + containerName + "' is invalid.", e);
        }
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
