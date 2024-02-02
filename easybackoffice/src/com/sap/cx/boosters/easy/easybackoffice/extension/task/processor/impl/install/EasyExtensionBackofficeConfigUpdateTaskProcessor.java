/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.common.AbstractEasyExtensionBackofficeConfigTaskProcessor;

/**
 * The type Backoffice easy extension service.
 */
public class EasyExtensionBackofficeConfigUpdateTaskProcessor extends AbstractEasyExtensionBackofficeConfigTaskProcessor {


    @Override
    protected void processTaskForBackoffice(EasyExtensionTaskModel task) {
        initBackofficeConfigUpdate(task, getExtension(task));
    }

}
