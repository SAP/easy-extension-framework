/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.setup;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import de.hybris.platform.core.initialization.SystemSetup;

/**
 * The system setup implementation for easy core extension
 */
@SystemSetup(extension = EasyCoreConstants.EXTENSIONNAME)
public class EasyCoreSystemSetup {

    private CloudStorageSynchronizer easyAzureBlobStorageSynchronizer;

    private EasyCoreHelper easyCoreHelper;

    /**
     * Create essential data.
     */
    @SystemSetup(process = SystemSetup.Process.UPDATE, type = SystemSetup.Type.ALL)
    public void createEssentialData() {
        // Add any initial data to import
    }

    /**
     * Create essential data.
     */
    @SystemSetup(process = SystemSetup.Process.INIT)
    public void cleanupBlobs() {
        if (easyCoreHelper.isAzureBlobMediaStorageStrategyUsed()) {
            easyAzureBlobStorageSynchronizer.cleanUpEasyBlobContainer();
        }
    }

    public void setEasyAzureBlobStorageSynchronizer(CloudStorageSynchronizer easyAzureBlobStorageSynchronizer) {
        this.easyAzureBlobStorageSynchronizer = easyAzureBlobStorageSynchronizer;
    }

    public void setEasyCoreHelper(EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }
}
