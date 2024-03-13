package com.sap.cx.boosters.easy.core.extension.task.configurer.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.extension.task.configurer.EasyExtensionTaskConfigurer;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.lang.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.List;

public class DefaultEasyExtensionTaskConfigurer implements EasyExtensionTaskConfigurer {

    private ModelService modelService;

    private EasyExtensionTaskType taskType;

    private List<String> applicableNodeTypes;

    private boolean applicableForStartup;

    private boolean applicableForInstallation;

    private boolean applicableForReInstallation;

    private boolean applicableForUnInstallation;

    private boolean applicableForLocalRepository;

    protected ConfigurationService configurationService;

    /**
     * configures the task for the local event
     *
     * @param event the local event
     * @return the configured task
     */
    @Override
    public EasyExtensionTaskModel configure(EasyLocalEventModel event) throws EasyExtensionTaskConfigurationException {
        if (!isEnabled()) {
            throw new EasyExtensionTaskConfigurationException("task not enabled.");
        }

        if (BooleanUtils.isFalse(applicableForLocalRepository) && event.getGlobalEvent().getRepository() instanceof EasyLocalRepositoryModel) {
            throw new EasyExtensionTaskConfigurationException(String.format("task '%s' is not applicable for local repository.", taskType.getCode()));
        }

        if (BooleanUtils.isTrue(event.getGlobalEvent().getStartup()) && !applicableForStartup) {
            throw new EasyExtensionTaskConfigurationException(String.format("task '%s' is not applicable for startup.", taskType.getCode()));
        }

        if (event.getGlobalEvent().getType() == EasyEventTypeEnum.REINSTALL_EXTENSION && !applicableForReInstallation) {
            throw new EasyExtensionTaskConfigurationException(String.format("task '%s' is not applicable for re-installation.", taskType.getCode()));
        }

        if (event.getGlobalEvent().getType() == EasyEventTypeEnum.UNINSTALL_EXTENSION && !applicableForUnInstallation) {
            throw new EasyExtensionTaskConfigurationException(String.format("task '%s' is not applicable for uninstallation.", taskType.getCode()));
        }

        if (event.getGlobalEvent().getType() == EasyEventTypeEnum.INSTALL_EXTENSION && !applicableForInstallation) {
            throw new EasyExtensionTaskConfigurationException(String.format("task '%s' is not applicable for uninstallation.", taskType.getCode()));
        }

        if (null != applicableNodeTypes && !applicableNodeTypes.contains(event.getNodeType())) {
            throw new EasyExtensionTaskConfigurationException(String.format("task '%s' is not applicable for node type '%s'", taskType.getCode(), event.getNodeType()));
        }

        return this.createTask(event);
    }

    protected EasyExtensionTaskModel createTask(EasyLocalEventModel event) {
        EasyExtensionTaskModel task = modelService.create(EasyExtensionTaskModel.class);
        task.setType(taskType);
        task.setLocalEvent(event);
        return task;
    }

    public void setTaskType(EasyExtensionTaskType taskType) {
        this.taskType = taskType;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setApplicableNodeTypes(List<String> applicableNodeTypes) {
        this.applicableNodeTypes = applicableNodeTypes;
    }

    public void setApplicableForStartup(boolean applicableForStartup) {
        this.applicableForStartup = applicableForStartup;
    }

    public void setApplicableForReInstallation(boolean applicableForReInstallation) {
        this.applicableForReInstallation = applicableForReInstallation;
    }

    public void setApplicableForUnInstallation(boolean applicableForUnInstallation) {
        this.applicableForUnInstallation = applicableForUnInstallation;
    }

    public boolean isEnabled() {
        if (taskType == EasyExtensionTaskType.SYNCHRONIZEWITHBLOBSTORAGE) {
            return StringUtils.equals(configurationService.getConfiguration().getString(EasyCoreConstants.MEDIA_DEFAULT_STORAGE_STRATEGY), EasyCoreConstants.CLOUD_AZURE_BLOB_STORAGE_STRATEGY);
        } else {
            return true;
        }
    }

    public void setApplicableForInstallation(boolean applicableForInstallation) {
        this.applicableForInstallation = applicableForInstallation;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setApplicableForLocalRepository(boolean applicableForLocalRepository) {
        this.applicableForLocalRepository = applicableForLocalRepository;
    }
}
