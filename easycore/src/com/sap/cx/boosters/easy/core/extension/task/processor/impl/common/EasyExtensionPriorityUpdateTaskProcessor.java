package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;

public class EasyExtensionPriorityUpdateTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private EasyExtensionDao easyExtensionGenericDao;

    @Override
    protected void processTask(EasyExtensionTaskModel task) {
        EasyExtensionModel extension = getExtension(task);
        int maxPriority = easyExtensionGenericDao.getMaxPriority();
        if (maxPriority <= 0) {
            extension.setPriority(100);
        } else {
            extension.setPriority(maxPriority + 100);
        }
        getModelService().save(extension);
    }

    public void setEasyExtensionGenericDao(EasyExtensionDao easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }

}
