/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.helper;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.helper.impl.DefaultEasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the installation directory of an event, while several nodes of a cluster work on it.
 */
@UnitTest
@DisplayName("Installation directory of an event")
class EasyInstallationDirectoryTest {

    private final DefaultEasyCoreHelper helper = new DefaultEasyCoreHelper();

    private MockedStatic<Registry> registry;
    private EasyExtensionModel extension;
    private EasyEventModel event;

    @BeforeEach
    void setUp() {
        final Tenant tenant = mock(Tenant.class);
        doReturn("junit").when(tenant).getTenantID();
        registry = mockStatic(Registry.class);
        registry.when(Registry::getCurrentTenant).thenReturn(tenant);

        final EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn("repo").when(repository).getCode();
        extension = mock(EasyExtensionModel.class);
        doReturn(repository).when(extension).getRepository();
        doReturn("demo").when(extension).getId();
        doReturn("/demo").when(extension).getPath();
        event = mock(EasyEventModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();
    }

    @AfterEach
    void tearDown() {
        registry.close();
    }

    @ParameterizedTest(name = "phase = \"{0}\"")
    @ValueSource(strings = {"flip", "flop", ""})
    @DisplayName("Uninstall: the directory is the same before and after another node has finished")
    void uninstallDoesNotDependOnOtherNodes(final String phase) {
        doReturn(true).when(extension).getInstalled();
        doReturn(phase).when(extension).getCurrentPhase();
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "rev1", ExtensionVersionType.AVAILABLE, "rev2")).when(extension).getRevision();
        doReturn(phase.isEmpty() ? "rev1" : phase).when(event).getInstalledPhase();
        final String before = helper.getInstallationDirectory(event);
        assertEquals(helper.getInstallationDirectory(extension), before);

        // What EasyExtensionPrepareInterceptor does when the first node is done
        doReturn(false).when(extension).getInstalled();
        doReturn(null).when(extension).getCurrentPhase();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "rev2")).when(extension).getRevision();

        assertEquals(before, helper.getInstallationDirectory(event));
        assertTrue(before.endsWith(Path.of("repo", phase.isEmpty() ? "rev1" : phase, "demo").toString()), before);
    }

    @ParameterizedTest
    @EnumSource(value = EasyEventTypeEnum.class, names = "UNINSTALL_EXTENSION", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Other events still need an installed extension")
    void otherEventsNeedInstalledExtension(final EasyEventTypeEnum type) {
        doReturn(type).when(event).getType();
        doReturn("flip").when(event).getInstalledPhase();
        doReturn(false).when(extension).getInstalled();

        assertThrows(EasySystemException.class, () -> helper.getInstallationDirectory(event));
    }

    @Test
    @DisplayName("Uninstall with an event without a phase still needs an installed extension")
    void uninstallWithoutPhase() {
        doReturn(null).when(event).getInstalledPhase();

        assertThrows(EasySystemException.class, () -> helper.getInstallationDirectory(event));
    }

    @Test
    @DisplayName("Uninstall from a local repository uses its source")
    void uninstallFromLocalRepository() {
        final EasyLocalRepositoryModel local = mock(EasyLocalRepositoryModel.class);
        doReturn("/work").when(local).getSourceLocation();
        doReturn(local).when(extension).getRepository();

        assertEquals(Path.of("/work", "demo").toString(), helper.getInstallationDirectory(event));
    }

    @ParameterizedTest(name = "phase = \"{0}\" → \"{1}\"")
    @CsvSource({",flip", "flop,flip", "flip,flop"})
    @DisplayName("Install: the directory is the same before and after the master node has finished")
    void installDoesNotDependOnOtherNodes(final String installedPhase, final String targetPhase) {
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();
        doReturn(installedPhase).when(event).getInstalledPhase();
        doReturn(installedPhase).when(extension).getCurrentPhase();
        final String before = helper.getAvailableVersionDirectory(event);
        assertEquals(helper.getAvailableVersionDirectory(extension), before);

        // What EasyExtensionVersionUpdateTaskProcessor does on the master node
        doReturn(true).when(extension).getInstalled();
        doReturn(targetPhase).when(extension).getCurrentPhase();

        assertEquals(before, helper.getAvailableVersionDirectory(event));
        assertTrue(before.endsWith(Path.of("repo", targetPhase, "demo").toString()), before);
    }

}
