package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.startup.EasyStartupLoadingStatusHolder;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class EasyReloadExtensionsListener extends AbstractEventListener<EasyStartupEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyReloadExtensionsListener.class);

    private EasyConfigurationHelper easyConfigurationHelper;

    private EasyCoreHelper easyCoreHelper;

    private EasyEventService easyEventService;


    private EasyEventProcessor easyEventProcessor;

    private CloudStorageSynchronizer easyCloudStorageSynchronizer;

    private EasyExtensionService easyExtensionService;

    private UserService userService;

    private EasyStartupLoadingStatusHolder easyStartupLoadingStatusHolder;

    private ModelService modelService;

    private int loadAttempts = 1;

    private long retryPauseMillis = 2000;

    @Override
    protected void onEvent(final EasyStartupEvent easyStartupEvent) {
        try {
            this.reloadExtensions();
        } finally {
            // The server waits for this before it accepts requests
            easyStartupLoadingStatusHolder.setEasyStartupLoadFinished();
        }
    }

    private void reloadExtensions() {
        LOG.info("Reloading installed easy extensions on startup.");
        final var originalUser = userService.getCurrentUser();
        userService.setCurrentUser(userService.getAdminUser());
        try {
            if (easyConfigurationHelper.isAzureBlobMediaStorageStrategyUsed() && !this.synchronizeFromBlobStorage()) {
                LOG.error("Startup blob sync failed, aborting extension reload to avoid running on stale or empty local files.");
                return;
            }
            // Snapshot taken here: any extension installed concurrently between this fetch and
            // createStartupEvents will not receive a startup REINSTALL event and will not be reloaded.
            final var installedExtensions = easyExtensionService.getInstalledExtensions();
            LOG.info("Startup reload snapshot: {} installed extension(s) found. Extensions installed concurrently after this point will NOT be reloaded on this startup.", installedExtensions.size());
            final var pendingExtensions = new ArrayList<>(installedExtensions);
            for (int attempt = 1; ; attempt++) {
                this.reload(pendingExtensions);
                if (pendingExtensions.isEmpty() || !this.pauseBeforeNextAttempt(attempt)) {
                    break;
                }
                LOG.warn("Trying again to reload: {}", ids(pendingExtensions));
            }
            if (pendingExtensions.isEmpty()) {
                LOG.info("Installed easy extensions reload complete on startup.");
            } else {
                LOG.error("Easy extensions that are not loaded on startup: {}", ids(pendingExtensions));
            }
        } finally {
            userService.setCurrentUser(originalUser);
        }
    }

    private boolean synchronizeFromBlobStorage() {
        for (int attempt = 1; ; attempt++) {
            try {
                easyCloudStorageSynchronizer.synchronizeFromBlobStorage(easyConfigurationHelper.getInstalledBaseEasyDirectory());
                return true;
            } catch (Exception exception) {
                LOG.error("Failed to synchronize the easy extensions from Blob Storage, attempt {}.", attempt, exception);
                if (!this.pauseBeforeNextAttempt(attempt)) {
                    return false;
                }
            }
        }
    }

    /**
     * Reloads the extensions, and removes those from the list that are loaded.
     */
    private void reload(final List<EasyExtensionModel> pendingExtensions) {
        // Filter out extensions whose on-disk directory is missing (e.g. blob sync incomplete or partial install).
        final var reloadableExtensions = pendingExtensions.stream().filter(this::hasLocalFiles).toList();
        LOG.info("Startup reload: {} of {} extension(s) have local files and will be reloaded.", reloadableExtensions.size(), pendingExtensions.size());
        easyEventService.createStartupEvents(reloadableExtensions).forEach(event -> {
            final EasyExtensionModel extension = event.getExtension();
            try {
                easyEventProcessor.processSynchronously(event);
                // A failed task does not throw, it is only visible in the status
                modelService.refresh(event);
                final EasyEventStatusType status = event.getStatus();
                if (status == EasyEventStatusType.SUCCESS || status == EasyEventStatusType.WARNING) {
                    easyStartupLoadingStatusHolder.addLoadedExtension(extension);
                    pendingExtensions.remove(extension);
                } else {
                    LOG.error("Reload of extension '{}' on startup ended with status {}, see the logs of event '{}'.", extension.getId(), status, event.getCode());
                }
            } catch (Exception exception) {
                LOG.error("Failed to reload extension '{}' on startup, continuing with remaining extensions.",
                        extension != null ? extension.getId() : event.getCode(), exception);
            }
        });
    }

    private boolean hasLocalFiles(final EasyExtensionModel extension) {
        try {
            final String dir = easyCoreHelper.getInstallationDirectory(extension);
            if (!new File(dir).exists()) {
                LOG.warn("Skipping startup reload of extension '{}': installation directory '{}' does not exist on disk.", extension.getId(), dir);
                return false;
            }
            return true;
        } catch (Exception exception) {
            LOG.warn("Skipping startup reload of extension '{}': could not resolve installation directory.", extension.getId(), exception);
            return false;
        }
    }

    /**
     * Waits a bit longer after each attempt.
     *
     * @return false if there is no further attempt
     */
    private boolean pauseBeforeNextAttempt(final int attempt) {
        if (attempt >= loadAttempts) {
            return false;
        }
        try {
            Thread.sleep(attempt * retryPauseMillis);
            return true;
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static List<String> ids(final List<EasyExtensionModel> extensions) {
        return extensions.stream().map(EasyExtensionModel::getId).toList();
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    /**
     * @param loadAttempts how often a failed synchronization or reload is tried in all
     */
    public void setLoadAttempts(final int loadAttempts) {
        this.loadAttempts = loadAttempts;
    }

    void setRetryPauseMillis(final long retryPauseMillis) {
        this.retryPauseMillis = retryPauseMillis;
    }

    public void setEasyStartupLoadingStatusHolder(final EasyStartupLoadingStatusHolder easyStartupLoadingStatusHolder) {
        this.easyStartupLoadingStatusHolder = easyStartupLoadingStatusHolder;
    }

    public void setUserService(final UserService userService) {
        this.userService = userService;
    }

    public void setEasyCloudStorageSynchronizer(final CloudStorageSynchronizer easyCloudStorageSynchronizer) {
        this.easyCloudStorageSynchronizer = easyCloudStorageSynchronizer;
    }

    public void setEasyExtensionService(final EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyEventProcessor(final EasyEventProcessor easyEventProcessor) {
        this.easyEventProcessor = easyEventProcessor;
    }

    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }

    public void setEasyConfigurationHelper(final EasyConfigurationHelper easyConfigurationHelper) {
        this.easyConfigurationHelper = easyConfigurationHelper;
    }

    public void setEasyCoreHelper(final EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }
}
