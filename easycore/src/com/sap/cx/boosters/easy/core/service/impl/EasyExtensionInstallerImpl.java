package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionInstaller;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtensionInitHook;
import com.sap.cx.boosters.easy.core.tasks.EasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public class EasyExtensionInstallerImpl implements EasyExtensionInstaller {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionInstallerImpl.class);

    private List<EasyExtensionInitHook> initHooks;

    private List<EasyExtensionTask> easyExtensionInstallationTasks;

    @Override
    public void loadEasyExtension(String repositoryCode, String extensionId, EasyExtensionReloadParameters reloadParameters) {

    }

    @Override
    public void loadEasyExtension(EasyExtension easyExtension, EasyExtensionReloadParameters reloadParameters) {
        LOG.debug("Loading Easy Extension {}", easyExtension.getName());
        final var start = Instant.now();
        try {
            beforeInitExtension(easyExtension);
            for (EasyExtensionTask task : easyExtensionInstallationTasks) {
                task.perform(easyExtension, reloadParameters);
            }
            afterInitExtension(easyExtension);
        } catch (final EasyCoreException exception) {
            this.handleException(easyExtension, reloadParameters, exception);
        }

        final Instant end = Instant.now();
        final Duration timeElapsed = Duration.between(start, end);
        LOG.debug("Easy Extension {} loaded in {} ms", easyExtension.getName(), timeElapsed.toMillis());
    }

    private void handleException(EasyExtension easyExtension, EasyExtensionReloadParameters reloadParameters, EasyCoreException exception) {
        //TODO - implement actions to handle extension reloading failure e.g. rollback
        LOG.error("Error initializing Easy Extension {}", easyExtension.getName(), exception);
    }

    private void beforeInitExtension(EasyExtension easyExtension) {
        initHooks.forEach(hook -> hook.beforeInit(easyExtension));
    }

//    protected void initExtension(final EasyExtension easyExtension, final EasyExtensionReloadParameters reloadParameters) throws EasyCoreException {
//        initScript(easyExtension, reloadParameters.shouldInitScript());
//    }

    private void afterInitExtension(EasyExtension easyExtension) {
        initHooks.forEach(hook -> hook.afterInit(easyExtension));
    }

    @Override
    public void uninstallEasyExtension(String repositoryCode, String extensionId) {
        throw new UnsupportedOperationException("Feature not supported yet");
    }

    @Override
    public void uninstallEasyExtension(EasyExtension easyExtension) {
        throw new UnsupportedOperationException("Feature not supported yet");
    }

    public void setInitHooks(List<EasyExtensionInitHook> initHooks) {
        this.initHooks = initHooks;
    }

    public void setEasyExtensionInstallationTasks(List<EasyExtensionTask> easyExtensionInstallationTasks) {
        this.easyExtensionInstallationTasks = easyExtensionInstallationTasks;
    }
}
