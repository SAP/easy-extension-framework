package com.sap.cx.boosters.easy.core.service;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;

public interface EasyExtensionInstaller {

    void loadEasyExtension(String repositoryCode, String extensionId,
                           final EasyExtensionReloadParameters reloadParameters);


    void loadEasyExtension(EasyExtension easyExtension, final EasyExtensionReloadParameters reloadParameters);

    void uninstallEasyExtension(String repositoryCode, String extensionId);

    void uninstallEasyExtension(EasyExtension easyExtension);
}
