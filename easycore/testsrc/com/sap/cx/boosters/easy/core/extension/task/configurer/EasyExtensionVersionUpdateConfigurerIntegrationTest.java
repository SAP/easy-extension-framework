package com.sap.cx.boosters.easy.core.extension.task.configurer;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.junit.Test;

import javax.annotation.Resource;

import static org.junit.Assert.assertEquals;

@IntegrationTest
public class EasyExtensionVersionUpdateConfigurerIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyExtensionTaskConfigurer easyVersionUpdateExtensionTaskConfigurer;

    @Resource
    private ConfigurationService configurationService;

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForStartup() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.REINSTALL_EXTENSION, true));

        easyVersionUpdateExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForReinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.REINSTALL_EXTENSION, false));
        easyVersionUpdateExtensionTaskConfigurer.configure(localEvent);
    }

    @Test
    public void configureForUninstallOnLocalNode() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.UNINSTALL_EXTENSION, false));
        assertEquals(EasyExtensionTaskType.VERSIONUPDATE, easyVersionUpdateExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForInstallOnLocalNode() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.INSTALL_EXTENSION, false));
        assertEquals(EasyExtensionTaskType.VERSIONUPDATE, easyVersionUpdateExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForInstallOnBackgroundProcessing() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-3");
        localEvent.setNodeType(configurationService.getConfiguration().getString("easy.master.nodegroup"));
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.INSTALL_EXTENSION, false));
        assertEquals(EasyExtensionTaskType.VERSIONUPDATE, easyVersionUpdateExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForUninstallOnBackgroundProcessing() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-3");
        localEvent.setNodeType(configurationService.getConfiguration().getString("easy.master.nodegroup"));
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.UNINSTALL_EXTENSION, false));
        assertEquals(EasyExtensionTaskType.VERSIONUPDATE, easyVersionUpdateExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForInstallOnBackoffice() throws EasyExtensionTaskConfigurationException {
        configureForBackoffice(EasyEventTypeEnum.INSTALL_EXTENSION);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForUnInstallOnBackoffice() throws EasyExtensionTaskConfigurationException {
        configureForBackoffice(EasyEventTypeEnum.UNINSTALL_EXTENSION);
    }

    private void configureForBackoffice(EasyEventTypeEnum eventType) throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-1");
        localEvent.setNodeType("backoffice");
        localEvent.setGlobalEvent(getGlobalEventByType(eventType, false));
        easyVersionUpdateExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForApi() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("api");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.INSTALL_EXTENSION, false));
        easyVersionUpdateExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForUninstallOnApi() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("api");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.UNINSTALL_EXTENSION, false));
        easyVersionUpdateExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForAccStorefront() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-2");
        localEvent.setNodeType("accstorefront");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.INSTALL_EXTENSION, false));
        easyVersionUpdateExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForUninstallOnAccStorefront() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-2");
        localEvent.setNodeType("accstorefront");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.UNINSTALL_EXTENSION, false));
        easyVersionUpdateExtensionTaskConfigurer.configure(localEvent);
    }

    private EasyEventModel getGlobalEventByType(EasyEventTypeEnum type, boolean startup) {
        EasyEventModel event = new EasyEventModel();
        event.setCode("T00001");
        event.setType(type);
        event.setStartup(startup);
        return event;
    }
}