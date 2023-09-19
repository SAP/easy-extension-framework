/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.extension.task.impl.install;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.easybackoffice.extension.task.impl.common.AbstractEasyExtensionBackofficeConfigTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;

/**
 * The type Backoffice easy extension service.
 */
public class EasyExtensionBackofficeConfigUpdateTask extends AbstractEasyExtensionBackofficeConfigTask {


    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension,
                                               final EasyExtensionActionParameters parameters) throws EasyCoreException {
        return initBackofficeConfigUpdate(easyExtension, parameters.getLocalEventId(), getTask());
    }

    @Override
    public boolean canHandle(EasyExtensionActionParameters parameters) {
        return !parameters.isStartup() && !parameters.isReinstall() && super.canHandle(parameters);
    }

    @Override
    public EasyEventTask getTask() {
        return EasyEventTask.BACKOFFICECONFIGUPDATE;
    }

}
