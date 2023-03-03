package com.sap.cx.boosters.easy.core.extension.task.hook.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.extension.task.hook.EasyExtensionTaskHook;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;

public abstract class AbstractEasyExtensionTaskHook implements EasyExtensionTaskHook {

    protected abstract boolean canHandleBefore(EasyExtension extension, EasyExtensionActionParameters parameters);

    protected abstract boolean canHandleAfter(EasyExtension extension, EasyExtensionActionParameters parameters);

    protected abstract EasyExtensionTaskResult performBefore(EasyExtension extension, EasyExtensionActionParameters parameters);

    protected abstract EasyExtensionTaskResult performAfter(EasyExtension extension, EasyExtensionActionParameters parameters);

    @Override
    public EasyExtensionTaskResult before(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        if (canHandleBefore(easyExtension, parameters)) {
            return performBefore(easyExtension, parameters);
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    @Override
    public EasyExtensionTaskResult after(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        if (canHandleAfter(easyExtension, parameters)) {
            return performAfter(easyExtension, parameters);
        }
        return EasyExtensionTaskResult.SUCCESS;
    }
}
