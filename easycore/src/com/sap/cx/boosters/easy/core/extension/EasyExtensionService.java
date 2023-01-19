/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;

import java.util.List;


/**
 * The interface Easy extension service.
 */
public interface EasyExtensionService {

    void installExtensions(List<EasyExtension> extensions, EasyExtensionActionParameters parameters);

    void installExtension(String repoCode, String extensionId, EasyExtensionActionParameters parameters)  throws EasyCoreException;

    void installExtension(EasyExtension extension, EasyExtensionActionParameters parameters)  throws EasyCoreException;

    void uninstallExtension(String repoCode, String extensionId, EasyExtensionActionParameters parameters)  throws EasyCoreException;

    void uninstallExtension(EasyExtension extension, EasyExtensionActionParameters parameters)  throws EasyCoreException;

    EasyExtension getExtensionByRepositoryCodeAndExtensionId(String repository, String extensionId) throws EasyCoreException;

}
