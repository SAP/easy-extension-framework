package com.sap.cx.boosters.easy.core.extension.task.scheduler.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.extension.task.configurer.EasyExtensionTaskConfigurer;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.extension.task.scheduler.EasyExtensionTaskScheduler;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.lang3.Strings;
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
    public void schedule(final EasyLocalEventModel event) {
        final List<EasyExtensionTaskModel> tasks = new LinkedList<>();

        for (final EasyExtensionTaskConfigurer configurer : getConfigurers(event)) {
            try {
                final EasyExtensionTaskModel task = configurer.configure(event);
                if (!Strings.CS.equals(event.getNodeType(), event.getGlobalEvent().getMasterNodeType()) && task.getType() == EasyExtensionTaskType.SYNCHRONIZEWITHBLOBSTORAGE) {
                    // Synchronize from blob storage is the first task on non-primary nodes
                    tasks.addFirst(task);
                } else {
                    tasks.add(task);
                }
            } catch (EasyExtensionTaskConfigurationException exception) {
                LOG.warn("Task configurer skipped for event '{}': {}", event.getGlobalEvent().getCode(), exception.getMessage());
            }
        }
        event.setTasks(tasks);
        modelService.save(event);
    }

    private List<EasyExtensionTaskConfigurer> getConfigurers(final EasyLocalEventModel event) {
        final List<EasyExtensionTaskConfigurer> configurers;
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


    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyExtensionInstallationTaskConfigurers(final List<EasyExtensionTaskConfigurer> easyExtensionInstallationTaskConfigurers) {
        this.easyExtensionInstallationTaskConfigurers = easyExtensionInstallationTaskConfigurers;
    }

    public void setEasyExtensionReInstallationTaskConfigurers(final List<EasyExtensionTaskConfigurer> easyExtensionReInstallationTaskConfigurers) {
        this.easyExtensionReInstallationTaskConfigurers = easyExtensionReInstallationTaskConfigurers;
    }

    public void setEasyExtensionUnInstallationTaskConfigurers(final List<EasyExtensionTaskConfigurer> easyExtensionUnInstallationTaskConfigurers) {
        this.easyExtensionUnInstallationTaskConfigurers = easyExtensionUnInstallationTaskConfigurers;
    }
}
