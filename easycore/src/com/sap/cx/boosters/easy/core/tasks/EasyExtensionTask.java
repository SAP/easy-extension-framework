package com.sap.cx.boosters.easy.core.tasks;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;

public interface EasyExtensionTask {

    void perform(EasyExtension easyExtension, EasyExtensionReloadParameters parameters) throws EasyCoreException;

}
