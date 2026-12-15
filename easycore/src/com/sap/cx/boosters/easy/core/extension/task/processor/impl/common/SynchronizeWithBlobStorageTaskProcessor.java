package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * The type Synchronize with blob storage task processor.
 */
public class SynchronizeWithBlobStorageTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(SynchronizeWithBlobStorageTaskProcessor.class);

    private ConfigurationService configurationService;

    private EasyConfigurationHelper easyConfigurationHelper;

    private CloudStorageSynchronizer easyCloudStorageSynchronizer;

    private List<String> forwardSyncNodeTypes = List.of();

    /**
     * @param task the easy extension task
     */
    @Override
    protected void processTask(final EasyExtensionTaskModel task) {
        final EasyExtensionModel extension = getExtension(task);
        final EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing synchronize with blob storage task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing synchronize with blob storage task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));

        final String nodeType = task.getLocalEvent().getNodeType();
        try {
            if (forwardSyncNodeTypes.contains(nodeType)) {
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Synchronizing to blob storage for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
                LOG.info("Synchronizing to blob storage for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
                easyCloudStorageSynchronizer.synchronizeToBlobStorage(easyConfigurationHelper.getInstalledBaseEasyDirectory());
            } else {
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Synchronizing from blob storage for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
                LOG.info("Synchronizing from blob storage for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
                easyCloudStorageSynchronizer.synchronizeFromBlobStorage(easyConfigurationHelper.getInstalledBaseEasyDirectory());
            }
        } catch (Exception exception) {
            throw new EasyExtensionTaskProcessingException("Blob storage synchronization failed..", exception);
        }
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executed synchronize with blob storage task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        LOG.info("Executed synchronize with blob storage task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configuration service
     */
    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    /**
     * Sets easy configuration helper.
     *
     * @param easyConfigurationHelper the easy configuration helper
     */
    public void setEasyConfigurationHelper(final EasyConfigurationHelper easyConfigurationHelper) {
        this.easyConfigurationHelper = easyConfigurationHelper;
    }

    /**
     * Sets easy cloud storage synchronizer.
     *
     * @param easyCloudStorageSynchronizer the easy cloud storage synchronizer
     */
    public void setEasyCloudStorageSynchronizer(final CloudStorageSynchronizer easyCloudStorageSynchronizer) {
        this.easyCloudStorageSynchronizer = easyCloudStorageSynchronizer;
    }


    /**
     * Sets forward sync node types.
     *
     * @param forwardSyncNodeTypes the forward sync node types
     */
    public void setForwardSyncNodeTypes(final List<String> forwardSyncNodeTypes) {
        this.forwardSyncNodeTypes = forwardSyncNodeTypes;
    }
}
