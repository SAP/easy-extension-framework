package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import org.apache.commons.lang3.BooleanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EasyExtensionPriorityUpdateTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionPriorityUpdateTaskProcessor.class);

    private EasyExtensionDao easyExtensionGenericDao;

    @Override
    protected void processTask(final EasyExtensionTaskModel task) {
        if (task.getLocalEvent().getGlobalEvent().getType() == EasyEventTypeEnum.INSTALL_EXTENSION) {
            final EasyExtensionModel extension = getExtension(task);
            if (BooleanUtils.isFalse(extension.getInstalled())) {
                LOG.info("Executing priority update. Existing priority: {}", extension.getPriority());
                if (extension.getPriority() == null || extension.getPriority() == 0) {
                    extension.setPriority(100);
                } else {
                    final int maxPriority = easyExtensionGenericDao.getMaxPriority();
                    extension.setPriority(maxPriority + 100);
                }
                getModelService().save(extension);
                LOG.info("Executed priority update. Updated priority: {}", extension.getPriority());
            } else {
                LOG.info("Extension was already installed. No update required for priority.");
            }
        } else {
            LOG.info("Priority update is not applicable for this event.");
        }

    }

    public void setEasyExtensionGenericDao(final EasyExtensionDao easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }

}
