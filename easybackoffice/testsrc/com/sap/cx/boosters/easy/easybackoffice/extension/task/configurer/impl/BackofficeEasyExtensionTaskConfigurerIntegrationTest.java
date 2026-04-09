/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.extension.task.configurer.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.configurer.EasyExtensionTaskConfigurer;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import jakarta.annotation.Resource;
import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

/**
 * Integration tests for {@link BackofficeEasyExtensionTaskConfigurer}.
 * <p>
 * Mirrors the pattern used in
 * {@link com.sap.cx.boosters.easy.core.extension.task.configurer.EasyExtensionCopyTaskConfigurerIntegrationTest}
 * but targets the backoffice-specific task configurer that rejects events on non-backoffice nodes.
 * </p>
 */
@IntegrationTest
public class BackofficeEasyExtensionTaskConfigurerIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyExtensionTaskConfigurer easyBackofficeConfigUpdateExtensionTaskConfigurer;

    @Test
    public void configure_NonStartup() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel event = buildLocalEvent(EasyEventTypeEnum.INSTALL_EXTENSION, false, "BO-T-001-1");

        assertNotNull(easyBackofficeConfigUpdateExtensionTaskConfigurer.configure(event));
    }

    @Test
    public void configure_Startup() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel event = buildLocalEvent(EasyEventTypeEnum.REINSTALL_EXTENSION, true, "BO-T-001-2");

        assertNotNull(easyBackofficeConfigUpdateExtensionTaskConfigurer.configure(event));
    }

    @Test
    public void configure_Reinstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel event = buildLocalEvent(EasyEventTypeEnum.REINSTALL_EXTENSION, false, "BO-T-001-3");

        assertNotNull(easyBackofficeConfigUpdateExtensionTaskConfigurer.configure(event));
    }

    @Test
    public void configure_Uninstall() throws EasyExtensionTaskConfigurationException {
        EasyLocalEventModel event = buildLocalEvent(EasyEventTypeEnum.UNINSTALL_EXTENSION, false, "BO-T-001-4");
        // Backoffice Configuration update is not applicable for uninstallation
        assertThrows(EasyExtensionTaskConfigurationException.class, () -> easyBackofficeConfigUpdateExtensionTaskConfigurer.configure(event));
    }

    private EasyLocalEventModel buildLocalEvent(EasyEventTypeEnum type, boolean startup,
                                                 String localCode) {
        EasyEventModel globalEvent = new EasyEventModel();
        globalEvent.setCode("BO-T-001");
        globalEvent.setType(type);
        globalEvent.setStartup(startup);

        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode(localCode);
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(globalEvent);
        return localEvent;
    }
}

