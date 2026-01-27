package com.sap.cx.boosters.easy.core.extension.task.configurer;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import org.junit.Test;

import jakarta.annotation.Resource;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

@IntegrationTest
public class EasyExtensionInitScriptConfigurerIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyExtensionTaskConfigurer easyInitScriptExtensionTaskConfigurer;

    @Test
    public void configureForStartup() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = configureEvent("T00001-0", "local", EasyEventTypeEnum.REINSTALL_EXTENSION, true);

        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForReinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = configureEvent("T00001-0", null, EasyEventTypeEnum.REINSTALL_EXTENSION, false);
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForUninstall() {
        EasyLocalEventModel localEvent = configureEvent("T00001-0", null, EasyEventTypeEnum.UNINSTALL_EXTENSION, false);
        assertThrows(EasyExtensionTaskConfigurationException.class, () -> easyInitScriptExtensionTaskConfigurer.configure(localEvent));
    }

    @Test
    public void configureForInstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = configureEvent("T00001-0", "local", EasyEventTypeEnum.INSTALL_EXTENSION, false);
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForBackoffice_Reinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = configureEvent("T00001-1", "backoffice", EasyEventTypeEnum.REINSTALL_EXTENSION, false);
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForApi() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = configureEvent("T00001-0", "api", EasyEventTypeEnum.INSTALL_EXTENSION, false);
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForApi_Reinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = configureEvent("T00001-0", "api", EasyEventTypeEnum.REINSTALL_EXTENSION, false);
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForAccStorefront() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = configureEvent("T00001-2", "accstorefront", EasyEventTypeEnum.INSTALL_EXTENSION, false);

        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForAccStorefront_Reinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = configureEvent("T00001-2", "accstorefront", EasyEventTypeEnum.REINSTALL_EXTENSION, false);
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    private EasyLocalEventModel configureEvent(String code, String nodeType, EasyEventTypeEnum eventType, boolean startup) {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode(code);
        localEvent.setNodeType(nodeType);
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
