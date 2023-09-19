package com.sap.cx.boosters.easy.core.attribute.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.lang3.StringUtils;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class EasyEventApplicableTasksHandler implements DynamicAttributeHandler<Collection<String>, EasyLocalEventModel> {

    private List<EasyExtensionTask> easyExtensionInstallationTasks;

    private List<EasyExtensionTask> easyExtensionUninstallationTasks;

    @Override
    public Collection<String> get(EasyLocalEventModel model) {
        if (null != model) {
            try {
                EasyExtensionActionParameters parameters = new ObjectMapper().readValue(model.getParameters(), EasyExtensionActionParameters.class);
                List<EasyExtensionTask> tasks;
                if (model.getGlobalEvent().getType() == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
                    tasks = easyExtensionUninstallationTasks;
                } else {
                    tasks = easyExtensionInstallationTasks;
                }
                return tasks.stream().filter(task -> shouldIncludeTask(task, parameters, model)).map(EasyExtensionTask::getTask)
                        .map(EasyEventTask::name).filter(taskName ->
                                !StringUtils.equalsAny(taskName, EasyEventTask.GENERIC.name(),
                                        EasyEventTask.UPDATEREPOSITORY.name())).toList();
            } catch (JsonProcessingException e) {
                return Collections.emptyList();
            }
        }
        return Collections.emptyList();
    }

    private boolean shouldIncludeTask(EasyExtensionTask task, EasyExtensionActionParameters parameters, EasyLocalEventModel event) {
        if (task.getTask() == EasyEventTask.BACKOFFICECONFIGUPDATE || task.getTask() == EasyEventTask.BACKOFFICECONFIGUNINSTALL) {
            return StringUtils.contains(event.getNodeType(), "backoffice");
        } else {
            return task.canHandle(parameters);
        }
    }

    @Override
    public void set(EasyLocalEventModel model, Collection<String> tasks) {
        throw new UnsupportedOperationException("Read only attribute is not allowed to edit.");
    }

    public void setEasyExtensionInstallationTasks(List<EasyExtensionTask> easyExtensionInstallationTasks) {
        this.easyExtensionInstallationTasks = easyExtensionInstallationTasks;
    }

    public void setEasyExtensionUninstallationTasks(List<EasyExtensionTask> easyExtensionUninstallationTasks) {
        this.easyExtensionUninstallationTasks = easyExtensionUninstallationTasks;
    }
}
