package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

/**
 * The type Synchronize with blob storage task processor.
 */
public class SynchronizeWithBlobStorageTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(SynchronizeWithBlobStorageTaskProcessor.class);

    private ConfigurationService configurationService;

    private CloudStorageSynchronizer easyCloudStorageSynchronizer;

    private List<String> forwardSyncNodeTypes;

    /**
     * @param task the easy extension task
     */
    @Override
    protected void processTask(EasyExtensionTaskModel task) {
        EasyExtensionModel extension = getExtension(task);
        EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing synchronize with blob storage task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing synchronize with blob storage task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));

        String nodeType = task.getLocalEvent().getNodeType();
        try {
            if (forwardSyncNodeTypes.contains(nodeType) && EasyEventTypeEnum.INSTALL_EXTENSION == getEventType(task)) {
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Synchronizing to blob storage for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
                LOG.info("Synchronizing to blob storage for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
                easyCloudStorageSynchronizer.synchronizeToBlobStorage(getInstalledBaseEasyDirectory());
            } else {
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Synchronizing from blob storage for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
                LOG.info("Synchronizing from blob storage for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
                easyCloudStorageSynchronizer.synchronizeFromBlobStorage(getInstalledBaseEasyDirectory());
            }
        } catch (MultipleCompilationErrorsException exception) {
            throw new EasyExtensionTaskProcessingException("Blob storage synchronization failed..", exception);
        }
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executed synchronize with blob storage task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        LOG.info("Executed synchronize with blob storage task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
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
