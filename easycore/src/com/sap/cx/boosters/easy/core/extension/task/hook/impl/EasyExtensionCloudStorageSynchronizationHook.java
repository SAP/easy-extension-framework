package com.sap.cx.boosters.easy.core.extension.task.hook.impl;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;

public class EasyExtensionCloudStorageSynchronizationHook extends AbstractEasyExtensionTaskHook {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionCloudStorageSynchronizationHook.class);

    private static final String CLOUD_AZURE_BLOB_STORAGE_STRATEGY = "cloudAzureBlobStorageStrategy";
    private static final String MEDIA_DEFAULT_STORAGE_STRATEGY = "media.default.storage.strategy";

    private ConfigurationService configurationService;

    private CloudStorageSynchronizer easyCloudStorageSynchronizer;

    @Override
    protected boolean canHandleBefore(EasyExtension extension, EasyExtensionActionParameters parameters) {
        return isCloudStorageEnabled() && parameters.isStartup() && extension.isInstalled();
    }

    @Override
    protected boolean canHandleAfter(EasyExtension extension, EasyExtensionActionParameters parameters) {
        return isCloudStorageEnabled() && !parameters.isStartup() && !extension.isInstalled();
    }

    @Override
    public EasyExtensionTaskResult performBefore(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        synchronizeFromBlobStorage();
        return EasyExtensionTaskResult.SUCCESS;
    }

    private void synchronizeFromBlobStorage() {
        easyCloudStorageSynchronizer.synchronizeFromBlobStorage(getInstalledBaseEasyDirectory());
    }

    private File getInstalledBaseEasyDirectory() {
        return Path.of(configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_BASE_DATA_DIRECTORY), EasyCoreConstants.BASE_INSTALLATION_DIR).toFile();
    }

    @Override
    public EasyExtensionTaskResult performAfter(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        synchronizeToBlobStorage();
        return EasyExtensionTaskResult.SUCCESS;
    }

    private void synchronizeToBlobStorage() {
        easyCloudStorageSynchronizer.synchronizeToBlobStorage(getInstalledBaseEasyDirectory());
    }

    private boolean isCloudStorageEnabled() {
        String defaultMediaStorageStrategy = configurationService.getConfiguration().getString(MEDIA_DEFAULT_STORAGE_STRATEGY);

        return StringUtils.equals(defaultMediaStorageStrategy, CLOUD_AZURE_BLOB_STORAGE_STRATEGY);
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setEasyCloudStorageSynchronizer(CloudStorageSynchronizer easyCloudStorageSynchronizer) {
        this.easyCloudStorageSynchronizer = easyCloudStorageSynchronizer;
    }

}
