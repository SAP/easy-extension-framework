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

import jakarta.annotation.Resource;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

@IntegrationTest
public class EasyExtensionImpExImportConfigurerIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyExtensionTaskConfigurer easyImpExImportExtensionTaskConfigurer;

    @Resource
    private ConfigurationService configurationService;

    @Test
    public void configureForStartup() {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "local", EasyEventTypeEnum.REINSTALL_EXTENSION, true);
        assertThrows(EasyExtensionTaskConfigurationException.class, () -> easyImpExImportExtensionTaskConfigurer.configure(localEvent));
    }

    @Test
    public void configureForReinstall() {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "local", EasyEventTypeEnum.REINSTALL_EXTENSION, false);
        assertThrows(EasyExtensionTaskConfigurationException.class, () -> easyImpExImportExtensionTaskConfigurer.configure(localEvent));
    }

    @Test
    public void configureForUninstallOnLocalNode() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "local", EasyEventTypeEnum.UNINSTALL_EXTENSION, false);
        assertEquals(EasyExtensionTaskType.IMPEXIMPORT, easyImpExImportExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForInstallOnLocalNode() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "local", EasyEventTypeEnum.INSTALL_EXTENSION, false);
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

    @Test
    public void configureForInstallOnBackoffice() {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-1", "backoffice", EasyEventTypeEnum.INSTALL_EXTENSION, false);
        assertThrows(EasyExtensionTaskConfigurationException.class, () -> easyImpExImportExtensionTaskConfigurer.configure(localEvent));
    }

    @Test
    public void configureForUnInstallOnBackoffice() {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-1", "backoffice", EasyEventTypeEnum.UNINSTALL_EXTENSION, false);
        assertThrows(EasyExtensionTaskConfigurationException.class, () -> easyImpExImportExtensionTaskConfigurer.configure(localEvent));
    }

    @Test
    public void configureForApi() {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "api", EasyEventTypeEnum.INSTALL_EXTENSION, false);
        assertThrows(EasyExtensionTaskConfigurationException.class, () -> easyImpExImportExtensionTaskConfigurer.configure(localEvent));
    }

    @Test
    public void configureForUninstallOnApi() {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-0", "api", EasyEventTypeEnum.UNINSTALL_EXTENSION, false);
        assertThrows(EasyExtensionTaskConfigurationException.class, () -> easyImpExImportExtensionTaskConfigurer.configure(localEvent));
    }

    @Test
    public void configureForAccStorefront() {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-2", "accstorefront", EasyEventTypeEnum.INSTALL_EXTENSION, false);
        assertThrows(EasyExtensionTaskConfigurationException.class, () -> easyImpExImportExtensionTaskConfigurer.configure(localEvent));
    }

    @Test
    public void configureForUninstallOnAccStorefront() {
        EasyLocalEventModel localEvent = getLocalEvent("T00001-2", "accstorefront", EasyEventTypeEnum.UNINSTALL_EXTENSION, false);
        assertThrows(EasyExtensionTaskConfigurationException.class, () -> easyImpExImportExtensionTaskConfigurer.configure(localEvent));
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
