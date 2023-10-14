package com.sap.cx.boosters.easy.core.extension.task.configurer;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import org.junit.Test;

import javax.annotation.Resource;

import static org.junit.Assert.assertEquals;

@IntegrationTest
public class EasyExtensionInitScriptConfigurerIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyExtensionTaskConfigurer easyInitScriptExtensionTaskConfigurer;

    @Test
    public void configureForStartup() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.REINSTALL_EXTENSION, true));

        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForReinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.REINSTALL_EXTENSION, false));
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test(expected = EasyExtensionTaskConfigurationException.class)
    public void configureForUninstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.UNINSTALL_EXTENSION, false));
        easyInitScriptExtensionTaskConfigurer.configure(localEvent);
    }

    @Test
    public void configureForInstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.INSTALL_EXTENSION, false));
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForBackoffice_Reinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-1");
        localEvent.setNodeType("backoffice");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.REINSTALL_EXTENSION, false));
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForApi() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("api");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.INSTALL_EXTENSION, false));
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForApi_Reinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-0");
        localEvent.setNodeType("api");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.REINSTALL_EXTENSION, false));
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForAccStorefront() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-2");
        localEvent.setNodeType("accstorefront");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.INSTALL_EXTENSION, false));
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    @Test
    public void configureForAccStorefront_Reinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode("T00001-2");
        localEvent.setNodeType("accstorefront");
        localEvent.setGlobalEvent(getGlobalEventByType(EasyEventTypeEnum.REINSTALL_EXTENSION, false));
        assertEquals(EasyExtensionTaskType.INITSCRIPT, easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType());
    }

    private EasyEventModel getGlobalEventByType(EasyEventTypeEnum type, boolean startup) {
        EasyEventModel event = new EasyEventModel();
        event.setCode("T00001");
        event.setType(type);
        event.setStartup(startup);
        return event;
    }
}