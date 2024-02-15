package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

/**
 * The type Synchronize with blob storage task processor.
 */
public class SynchronizeWithBlobStorageTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private ConfigurationService configurationService;

    private CloudStorageSynchronizer easyCloudStorageSynchronizer;

    private List<String> forwardSyncNodeTypes;

    /**
     * @param task the easy extension task
     */
    @Override
    protected void processTask(EasyExtensionTaskModel task) {
        String nodeType = task.getLocalEvent().getNodeType();
        if (forwardSyncNodeTypes.contains(nodeType) && EasyEventTypeEnum.INSTALL_EXTENSION == getEventType(task)) {
            easyCloudStorageSynchronizer.synchronizeToBlobStorage(getInstalledBaseEasyDirectory());
        } else {
            easyCloudStorageSynchronizer.synchronizeFromBlobStorage(getInstalledBaseEasyDirectory());
        }
    }

    private File getInstalledBaseEasyDirectory() {
        return Path.of(configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_BASE_DATA_DIRECTORY), EasyCoreConstants.BASE_INSTALLATION_DIR).toFile();
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configuration service
     */
    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    /**
     * Sets easy cloud storage synchronizer.
     *
     * @param easyCloudStorageSynchronizer the easy cloud storage synchronizer
     */
    public void setEasyCloudStorageSynchronizer(CloudStorageSynchronizer easyCloudStorageSynchronizer) {
        this.easyCloudStorageSynchronizer = easyCloudStorageSynchronizer;
    }


    /**
     * Sets forward sync node types.
     *
     * @param forwardSyncNodeTypes the forward sync node types
     */
    public void setForwardSyncNodeTypes(List<String> forwardSyncNodeTypes) {
        this.forwardSyncNodeTypes = forwardSyncNodeTypes;
    }
}
