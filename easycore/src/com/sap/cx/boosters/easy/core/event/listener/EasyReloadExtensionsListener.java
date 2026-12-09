package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.user.UserService;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EasyReloadExtensionsListener extends AbstractEventListener<EasyStartupEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyReloadExtensionsListener.class);

    private EasyConfigurationHelper easyConfigurationHelper;

    private EasyEventService easyEventService;


    private EasyEventProcessor easyEventProcessor;

    private CloudStorageSynchronizer easyCloudStorageSynchronizer;

    private EasyExtensionService easyExtensionService;

    private UserService userService;

    @Override
    protected void onEvent(EasyStartupEvent easyStartupEvent) {
        LOG.info("Reloading installed easy extensions on startup.");
        userService.setCurrentUser(userService.getAdminUser());
        try {
            if (easyConfigurationHelper.isAzureBlobMediaStorageStrategyUsed()) {
                easyCloudStorageSynchronizer.synchronizeFromBlobStorage(easyConfigurationHelper.getInstalledBaseEasyDirectory());
            }
            easyEventService.createStartupEvents(easyExtensionService.getInstalledExtensions()).forEach(easyEventProcessor::processSynchronously);
            LOG.info("Installed easy extensions reload complete on startup.");
        } catch (MultipleCompilationErrorsException exception) {
            throw new EasyExtensionTaskProcessingException("Groovy compilation error occurred", exception);
        }
    }

    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    public void setEasyCloudStorageSynchronizer(CloudStorageSynchronizer easyCloudStorageSynchronizer) {
        this.easyCloudStorageSynchronizer = easyCloudStorageSynchronizer;
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyEventProcessor(EasyEventProcessor easyEventProcessor) {
        this.easyEventProcessor = easyEventProcessor;
    }

    public void setEasyEventService(EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }

    public void setEasyConfigurationHelper(EasyConfigurationHelper easyConfigurationHelper) {
        this.easyConfigurationHelper = easyConfigurationHelper;
    }
}
