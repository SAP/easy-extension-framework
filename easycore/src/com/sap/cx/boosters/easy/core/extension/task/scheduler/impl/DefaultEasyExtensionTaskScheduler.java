package com.sap.cx.boosters.easy.core.extension.task.scheduler.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.extension.task.configurer.EasyExtensionTaskConfigurer;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.extension.task.scheduler.EasyExtensionTaskScheduler;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedList;
import java.util.List;

public class DefaultEasyExtensionTaskScheduler implements EasyExtensionTaskScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyExtensionTaskScheduler.class);

    private ModelService modelService;

    private List<EasyExtensionTaskConfigurer> easyExtensionInstallationTaskConfigurers;

    private List<EasyExtensionTaskConfigurer> easyExtensionReInstallationTaskConfigurers;

    private List<EasyExtensionTaskConfigurer> easyExtensionUnInstallationTaskConfigurers;

    /**
     * @param event the local event
     */
    @Override
    public void schedule(EasyLocalEventModel event) {
        List<EasyExtensionTaskModel> tasks = new LinkedList<>();

        for (EasyExtensionTaskConfigurer configurer : getConfigurers(event)) {
            try {
                EasyExtensionTaskModel task = configurer.configure(event);
                if (!StringUtils.equals(event.getNodeType(), event.getGlobalEvent().getMasterNodeType()) && task.getType() == EasyExtensionTaskType.SYNCHRONIZEWITHBLOBSTORAGE) {
                    // Synchronize from blob storage is first task on non-master nodes
                    tasks.add(0, task);
                } else {
                    tasks.add(task);
                }
            } catch (EasyExtensionTaskConfigurationException exception) {
                LOG.debug("Task is not applicable for the event. Ignoring..");
                LOG.debug(exception.getMessage(), exception);
            }
        }
        event.setTasks(tasks);
        modelService.save(event);
    }

    private List<EasyExtensionTaskConfigurer> getConfigurers(EasyLocalEventModel event) {
        List<EasyExtensionTaskConfigurer> configurers;
        if (event.getGlobalEvent().getType() == EasyEventTypeEnum.INSTALL_EXTENSION) {
            configurers = easyExtensionInstallationTaskConfigurers;
        } else if (event.getGlobalEvent().getType() == EasyEventTypeEnum.REINSTALL_EXTENSION) {
            configurers = easyExtensionReInstallationTaskConfigurers;
        } else if (event.getGlobalEvent().getType() == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            configurers = easyExtensionUnInstallationTaskConfigurers;
        } else {
            throw new UnsupportedOperationException("Unsupported event type.");
        }
        return configurers;
    }


    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyExtensionInstallationTaskConfigurers(List<EasyExtensionTaskConfigurer> easyExtensionInstallationTaskConfigurers) {
        this.easyExtensionInstallationTaskConfigurers = easyExtensionInstallationTaskConfigurers;
    }

    public void setEasyExtensionReInstallationTaskConfigurers(List<EasyExtensionTaskConfigurer> easyExtensionReInstallationTaskConfigurers) {
        this.easyExtensionReInstallationTaskConfigurers = easyExtensionReInstallationTaskConfigurers;
    }

    public void setEasyExtensionUnInstallationTaskConfigurers(List<EasyExtensionTaskConfigurer> easyExtensionUnInstallationTaskConfigurers) {
        this.easyExtensionUnInstallationTaskConfigurers = easyExtensionUnInstallationTaskConfigurers;
    }
}
