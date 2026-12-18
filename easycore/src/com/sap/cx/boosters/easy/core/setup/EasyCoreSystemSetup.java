/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.setup;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import de.hybris.platform.core.initialization.SystemSetup;
import de.hybris.platform.impex.jalo.ImpExManager;
import de.hybris.platform.util.Utilities;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.nio.file.Path;

/**
 * The system setup implementation for easy core extension
 */
@SystemSetup(extension = EasyCoreConstants.EXTENSIONNAME)
public class EasyCoreSystemSetup {

    private CloudStorageSynchronizer easyAzureBlobStorageSynchronizer;
    private EasyCoreHelper easyCoreHelper;
    private EasySystemRepositoryInitializer easySystemRepositoryInitializer;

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

    /**
     * Create essential data.
     */
    @SystemSetup(process = SystemSetup.Process.INIT)
    public void setupLocalRepository() throws FileNotFoundException {
        final Path localRepositoryImpexPath = Path.of(Utilities.getPlatformConfig().getSystemConfig().getConfigDir().getAbsolutePath(), "local-repository.impex");
        if (localRepositoryImpexPath.toFile().exists()) {
            ImpExManager.getInstance().importData(new FileInputStream(localRepositoryImpexPath.toFile()), "UTF-8", false);
        }
    }

    /**
     * Import system repositories from classpath impex, then update each to its configured
     * release and install extensions marked with installOnInit=true.
     */
    @SystemSetup(process = SystemSetup.Process.INIT, type = SystemSetup.Type.PROJECT)
    public void setupSystemRepositories() {
        ImpExManager.getInstance().importData(
                getClass().getResourceAsStream("/easycore/system/repositories/system_repositories.impex"),
                "UTF-8", false);
        easySystemRepositoryInitializer.initializeSystemRepositories();
    }

    public void setEasyAzureBlobStorageSynchronizer(final CloudStorageSynchronizer easyAzureBlobStorageSynchronizer) {
        this.easyAzureBlobStorageSynchronizer = easyAzureBlobStorageSynchronizer;
    }

    public void setEasyCoreHelper(final EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }

    public void setEasySystemRepositoryInitializer(final EasySystemRepositoryInitializer easySystemRepositoryInitializer) {
        this.easySystemRepositoryInitializer = easySystemRepositoryInitializer;
    }
}
