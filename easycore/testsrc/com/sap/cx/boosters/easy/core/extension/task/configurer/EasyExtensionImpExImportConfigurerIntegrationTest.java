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
public class EasyExtensionImpExImportConfigurerIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyExtensionTaskConfigurer easyImpExImportExtensionTaskConfigurer;

    @Resource
    private ConfigurationService configurationService;

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForStartup() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "local",EasyEventTypeEnum.REINSTALL_EXTENSION, true);
        easyImpExImportExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForReinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "local",EasyEventTypeEnum.REINSTALL_EXTENSION, false);
        easyImpExImportExtensionTaskConfigurer.configure(localEvent);
    }

    @Test
    public void configureForUninstallOnLocalNode() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "local",EasyEventTypeEnum.UNINSTALL_EXTENSION, false);
        assertEquals(EasyExtensionTaskType.IMPEXIMPORT, easyImpExImportExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForInstallOnLocalNode() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "local",EasyEventTypeEnum.INSTALL_EXTENSION, false);
        assertEquals(EasyExtensionTaskType.IMPEXIMPORT, easyImpExImportExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForInstallOnBackgroundProcessing() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-3",
                configurationService.getConfiguration().getString("easy.master.nodegroup"),
                EasyEventTypeEnum.INSTALL_EXTENSION, false);
        assertEquals(EasyExtensionTaskType.IMPEXIMPORT, easyImpExImportExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForUninstallOnBackgroundProcessing() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-3",
                configurationService.getConfiguration().getString("easy.master.nodegroup"),
                EasyEventTypeEnum.UNINSTALL_EXTENSION, false);
        assertEquals(EasyExtensionTaskType.IMPEXIMPORT, easyImpExImportExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForInstallOnBackoffice() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-1", "backoffice", EasyEventTypeEnum.INSTALL_EXTENSION, false);
        easyImpExImportExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForUnInstallOnBackoffice() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-1", "backoffice", EasyEventTypeEnum.UNINSTALL_EXTENSION, false);
        easyImpExImportExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForApi() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "api", EasyEventTypeEnum.INSTALL_EXTENSION, false);
        easyImpExImportExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForUninstallOnApi() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "api", EasyEventTypeEnum.UNINSTALL_EXTENSION, false);
        easyImpExImportExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForAccStorefront() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-2", "accstorefront", EasyEventTypeEnum.INSTALL_EXTENSION, false);
        easyImpExImportExtensionTaskConfigurer.configure(localEvent);
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForUninstallOnAccStorefront() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-2", "accstorefront", EasyEventTypeEnum.UNINSTALL_EXTENSION, false);
        easyImpExImportExtensionTaskConfigurer.configure(localEvent);
    }

    private EasyLocalEventModel getLocalEvent(String code, String type, EasyEventTypeEnum eventType, boolean startup) {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode(code);
        localEvent.setNodeType(type);
        localEvent.setGlobalEvent(getGlobalEventByType(eventType, startup));
        return localEvent;
    }

    private EasyEventModel getGlobalEventByType(EasyEventTypeEnum type, boolean startup) {
        EasyEventModel event = new EasyEventModel();
        event.setCode("T00001");
        event.setType(type);
        event.setStartup(startup);
        return event;
    }
}