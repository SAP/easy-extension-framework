package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.startup.EasyStartupLoadingStatusHolder;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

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
            if (easyConfigurationHelper.isAzureBlobMediaStorageStrategyUsed()) {
                try {
                    easyCloudStorageSynchronizer.synchronizeFromBlobStorage(easyConfigurationHelper.getInstalledBaseEasyDirectory());
                } catch (Exception exception) {
                    LOG.error("Startup blob sync failed — aborting extension reload to avoid running on stale or empty local files.", exception);
                    return;
                }
            }
            // Snapshot taken here: any extension installed concurrently between this fetch and
            // createStartupEvents will not receive a startup REINSTALL event and will not be reloaded.
            final var installedExtensions = easyExtensionService.getInstalledExtensions();
            LOG.info("Startup reload snapshot: {} installed extension(s) found. Extensions installed concurrently after this point will NOT be reloaded on this startup.", installedExtensions.size());
            // Filter out extensions whose on-disk directory is missing (e.g. blob sync incomplete or partial install).
            final var reloadableExtensions = installedExtensions.stream().filter(ext -> {
                try {
                    final String dir = easyCoreHelper.getInstallationDirectory(ext);
                    if (!new File(dir).exists()) {
                        LOG.warn("Skipping startup reload of extension '{}': installation directory '{}' does not exist on disk.", ext.getId(), dir);
                        return false;
                    }
                    return true;
                } catch (Exception exception) {
                    LOG.warn("Skipping startup reload of extension '{}': could not resolve installation directory.", ext.getId(), exception);
                    return false;
                }
            }).toList();
            LOG.info("Startup reload: {} of {} extension(s) have local files and will be reloaded.", reloadableExtensions.size(), installedExtensions.size());
            easyEventService.createStartupEvents(reloadableExtensions).forEach(event -> {
                try {
                    easyEventProcessor.processSynchronously(event);
                } catch (Exception exception) {
                    LOG.error("Failed to reload extension '{}' on startup — continuing with remaining extensions.",
                            event.getExtension() != null ? event.getExtension().getId() : event.getCode(), exception);
                }
            });
            LOG.info("Installed easy extensions reload complete on startup.");
        } finally {
            userService.setCurrentUser(originalUser);
        }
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
