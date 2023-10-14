package com.sap.cx.boosters.easy.core.extension.task.configurer;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.junit.Before;
import org.junit.Test;

import javax.annotation.Resource;

import static org.junit.Assert.assertEquals;

@IntegrationTest
public class EasyExtensionSynchronizeWithBlobStorageConfigurerIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyExtensionTaskConfigurer easySynchronizeWithBlobStorageExtensionTaskConfigurer;

    @Resource
    private ConfigurationService configurationService;

    @Before
    public void setUp() {
        configurationService.getConfiguration().setProperty(EasyCoreConstants.MEDIA_DEFAULT_STORAGE_STRATEGY, "localFileMediaStorageStrategy");
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForStartup() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.REINSTALL_EXTENSION, true));

        easySynchronizeWithBlobStorageExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForReinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.REINSTALL_EXTENSION, false));
        easySynchronizeWithBlobStorageExtensionTaskConfigurer.configure(localEvent);
    }

    @Test
    public void configureForReinstallBlobMediaStrategy() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.REINSTALL_EXTENSION, false));
        configurationService.getConfiguration().setProperty(EasyCoreConstants.MEDIA_DEFAULT_STORAGE_STRATEGY, EasyCoreConstants.CLOUD_AZURE_BLOB_STORAGE_STRATEGY);
        assertEquals(EasyExtensionTaskType.SYNCHRONIZEWITHBLOBSTORAGE, easySynchronizeWithBlobStorageExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForUninstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.UNINSTALL_EXTENSION, false));
        easySynchronizeWithBlobStorageExtensionTaskConfigurer.configure(localEvent);
    }

    @Test
    public void configureForUninstallBlobMediaStrategy() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.UNINSTALL_EXTENSION, false));
        configurationService.getConfiguration().setProperty(EasyCoreConstants.MEDIA_DEFAULT_STORAGE_STRATEGY, EasyCoreConstants.CLOUD_AZURE_BLOB_STORAGE_STRATEGY);
        assertEquals(EasyExtensionTaskType.SYNCHRONIZEWITHBLOBSTORAGE, easySynchronizeWithBlobStorageExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForInstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.INSTALL_EXTENSION, false));
        easySynchronizeWithBlobStorageExtensionTaskConfigurer.configure(localEvent);
    }

    @Test
    public void configureForInstallBlobMediaStrategy() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.INSTALL_EXTENSION, false));
        configurationService.getConfiguration().setProperty(EasyCoreConstants.MEDIA_DEFAULT_STORAGE_STRATEGY, EasyCoreConstants.CLOUD_AZURE_BLOB_STORAGE_STRATEGY);
        assertEquals(EasyExtensionTaskType.SYNCHRONIZEWITHBLOBSTORAGE, easySynchronizeWithBlobStorageExtensionTaskConfigurer.configure(localEvent).getType());
    }

    private EasyEventModel getGlobalEventByType(EasyEventTypeEnum type, boolean startup) {
        EasyEventModel event = new EasyEventModel();
        event.setCode("T00001");
        event.setType(type);
        event.setStartup(startup);
        return event;
    }
}