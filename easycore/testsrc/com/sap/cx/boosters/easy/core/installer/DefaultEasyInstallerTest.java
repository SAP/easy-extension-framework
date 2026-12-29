/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.installer;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.installer.impl.DefaultEasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.configuration2.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@UnitTest
class DefaultEasyInstallerTest {

    private static final String REPO_CODE = "test-repo";
    private static final String EXTENSION_ID = "test-extension";
    private static final String EVENT_CODE = "EVT-001";

    @InjectMocks
    private DefaultEasyInstaller installer;

    @Mock
    private EasyExtensionService easyExtensionService;

    @Mock
    private EasyRepositoryService easyRepositoryService;

    @Mock
    private EasyEventService easyEventService;

    @Mock
    private EasyEventProcessor easyEventProcessor;

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private Configuration configuration;

    @Mock
    private ModelService modelService;

    @Mock
    private ClusterService clusterService;

    private boolean initializing;

    @Mock
    private EasyRepositoryModel repositoryModel;

    @Mock
    private EasySystemGitRepositoryModel systemRepositoryModel;

    @Mock
    private EasyExtensionModel extensionModel;

    @Mock
    private EasyEventModel eventModel;

    @BeforeEach
    void setUp() throws Exception {
        installer = new DefaultEasyInstaller() {
            @Override
            protected boolean isInitializing() {
                return initializing;
            }
        };
        installer.setMasterNodeGroup("integration");
        MockitoAnnotations.openMocks(this).close();
        when(eventModel.getCode()).thenReturn(EVENT_CODE);
        when(repositoryModel.getCode()).thenReturn(REPO_CODE);
        when(extensionModel.getId()).thenReturn(EXTENSION_ID);
        when(extensionModel.getInstalled()).thenReturn(false);
        when(easyRepositoryService.getRepositoryByCode(REPO_CODE)).thenReturn(repositoryModel);
        when(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID))
                .thenReturn(extensionModel);
    }

    // ── updateRepository ──────────────────────────────────────────────────

    @Test
    void updateRepository_async_submitsEventAndReturnsCode() {
        when(easyEventService.createEvent(repositoryModel, EasyEventTypeEnum.UPDATE_REPOSITORY))
                .thenReturn(eventModel);

        String result = installer.updateRepository(REPO_CODE);

        assertEquals(EVENT_CODE, result);
        verify(easyEventProcessor).process(eventModel);
        verify(easyEventProcessor, never()).processSynchronously(any());
    }

    @Test
    void updateRepository_sync_processesEventSynchronouslyAndReturnsCode() {
        when(easyEventService.createEvent(repositoryModel, EasyEventTypeEnum.UPDATE_REPOSITORY))
                .thenReturn(eventModel);

        String result = installer.updateRepository(REPO_CODE, false);

        assertEquals(EVENT_CODE, result);
        verify(easyEventProcessor).processSynchronously(eventModel);
        verify(easyEventProcessor, never()).process(any());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void updateRepository_withAsyncFlag_routesCorrectly(boolean async) {
        when(easyEventService.createEvent(repositoryModel, EasyEventTypeEnum.UPDATE_REPOSITORY))
                .thenReturn(eventModel);

        String result = installer.updateRepository(REPO_CODE, async);

        assertEquals(EVENT_CODE, result);
        if (async) {
            verify(easyEventProcessor).process(eventModel);
        } else {
            verify(easyEventProcessor).processSynchronously(eventModel);
        }
    }

    // ── install ───────────────────────────────────────────────────────────

    @Test
    void install_noConfig_async_submitsInstallEventAndReturnsCode() throws EasyCoreException {
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.INSTALL_EXTENSION))
                .thenReturn(eventModel);

        String result = installer.install(REPO_CODE, EXTENSION_ID);

        assertEquals(EVENT_CODE, result);
        verify(easyExtensionService, never()).saveExtensionConfiguration(any(), any());
        verify(easyEventProcessor).process(eventModel);
    }

    @Test
    void install_withConfig_savesConfigurationBeforeCreatingEvent() throws EasyCoreException {
        Map<String, Object> config = Map.of("key", "value");
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.INSTALL_EXTENSION))
                .thenReturn(eventModel);

        installer.install(REPO_CODE, EXTENSION_ID, config);

        verify(easyExtensionService).saveExtensionConfiguration(extensionModel, config);
        verify(easyEventProcessor).process(eventModel);
    }

    @Test
    void install_emptyConfig_doesNotSaveConfiguration() throws EasyCoreException {
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.INSTALL_EXTENSION))
                .thenReturn(eventModel);

        installer.install(REPO_CODE, EXTENSION_ID, Map.of());

        verify(easyExtensionService, never()).saveExtensionConfiguration(any(), any());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void install_withAsyncFlag_routesCorrectly(boolean async) throws EasyCoreException {
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.INSTALL_EXTENSION))
                .thenReturn(eventModel);

        installer.install(REPO_CODE, EXTENSION_ID, null, async);

        if (async) {
            verify(easyEventProcessor).process(eventModel);
        } else {
            verify(easyEventProcessor).processSynchronously(eventModel);
        }
    }

    // ── reinstall ─────────────────────────────────────────────────────────

    @Test
    void install_sync_onOtherNodeOfCluster_isRefusedBeforeAnythingIsSaved() throws EasyCoreException {
        when(clusterService.isClusteringEnabled()).thenReturn(true);
        when(clusterService.getClusterGroups()).thenReturn(Set.of("worker"));

        final String message = assertThrows(EasyCoreException.class,
                () -> installer.install(REPO_CODE, EXTENSION_ID, Map.of("key", "value"), false)).getMessage();

        assertTrue(message.contains("not in the master node group 'integration'"), message);
        verifyNoInteractions(easyEventService, easyEventProcessor);
        verify(easyExtensionService, never()).saveExtensionConfiguration(any(), any());
    }

    @ParameterizedTest(name = "cluster {0}, group {1}, initializing {2}, async {3}")
    @CsvSource({"true, integration, false, false", "true, worker, true, false", "true, worker, false, true", "false, worker, false, false"})
    void install_isAllowed(boolean cluster, String group, boolean initialization, boolean async) throws EasyCoreException {
        when(clusterService.isClusteringEnabled()).thenReturn(cluster);
        when(clusterService.getClusterGroups()).thenReturn(Set.of("other", group));
        initializing = initialization;
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.INSTALL_EXTENSION)).thenReturn(eventModel);

        assertEquals(EVENT_CODE, installer.install(REPO_CODE, EXTENSION_ID, null, async));

        verify(easyEventProcessor, times(async ? 1 : 0)).process(eventModel);
        verify(easyEventProcessor, times(async ? 0 : 1)).processSynchronously(eventModel);
    }

    @Test
    void reinstall_async_submitsReinstallEventAndReturnsCode() {
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.REINSTALL_EXTENSION))
                .thenReturn(eventModel);

        String result = installer.reinstall(REPO_CODE, EXTENSION_ID);

        assertEquals(EVENT_CODE, result);
        verify(easyEventProcessor).process(eventModel);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void reinstall_withAsyncFlag_routesCorrectly(boolean async) {
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.REINSTALL_EXTENSION))
                .thenReturn(eventModel);

        String result = installer.reinstall(REPO_CODE, EXTENSION_ID, async);

        assertEquals(EVENT_CODE, result);
        if (async) {
            verify(easyEventProcessor).process(eventModel);
        } else {
            verify(easyEventProcessor).processSynchronously(eventModel);
        }
    }

    // ── uninstall ─────────────────────────────────────────────────────────

    @Test
    void uninstall_async_submitsUninstallEventAndReturnsCode() throws EasyCoreException {
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.UNINSTALL_EXTENSION))
                .thenReturn(eventModel);

        String result = installer.uninstall(REPO_CODE, EXTENSION_ID);

        assertEquals(EVENT_CODE, result);
        verify(easyEventProcessor).process(eventModel);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void uninstall_withAsyncFlag_routesCorrectly(boolean async) throws EasyCoreException {
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.UNINSTALL_EXTENSION))
                .thenReturn(eventModel);

        String result = installer.uninstall(REPO_CODE, EXTENSION_ID, async);

        assertEquals(EVENT_CODE, result);
        if (async) {
            verify(easyEventProcessor).process(eventModel);
        } else {
            verify(easyEventProcessor).processSynchronously(eventModel);
        }
    }

    // ── system item locking ───────────────────────────────────────────────

    @Test
    void uninstall_systemExtension_lockingEnabled_throws() {
        when(extensionModel.getRepository()).thenReturn(systemRepositoryModel);
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(configuration.getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true)).thenReturn(true);

        assertThrows(EasyCoreException.class, () -> installer.uninstall(REPO_CODE, EXTENSION_ID));
        verify(easyEventProcessor, never()).process(any());
    }

    @Test
    void uninstall_systemExtension_lockingDisabled_succeeds() throws EasyCoreException {
        when(extensionModel.getRepository()).thenReturn(systemRepositoryModel);
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(configuration.getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true)).thenReturn(false);
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.UNINSTALL_EXTENSION))
                .thenReturn(eventModel);

        String result = installer.uninstall(REPO_CODE, EXTENSION_ID);

        assertEquals(EVENT_CODE, result);
        verify(easyEventProcessor).process(eventModel);
    }

    @Test
    void install_systemExtension_alwaysAllowed() throws EasyCoreException {
        when(extensionModel.getRepository()).thenReturn(systemRepositoryModel);
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.INSTALL_EXTENSION))
                .thenReturn(eventModel);

        String result = installer.install(REPO_CODE, EXTENSION_ID);

        assertEquals(EVENT_CODE, result);
        verify(easyEventProcessor).process(eventModel);
    }

    @Test
    void updateRepository_withRelease_systemRepo_setsReleaseAndUpdates() throws EasyCoreException {
        when(easyRepositoryService.getRepositoryByCode(REPO_CODE)).thenReturn(systemRepositoryModel);
        when(easyEventService.createEvent(systemRepositoryModel, EasyEventTypeEnum.UPDATE_REPOSITORY))
                .thenReturn(eventModel);

        String result = installer.updateRepository(REPO_CODE, "v1.2.0", true);

        assertEquals(EVENT_CODE, result);
        verify(systemRepositoryModel).setRelease("v1.2.0");
        verify(modelService).save(systemRepositoryModel);
        verify(easyEventProcessor).process(eventModel);
    }

    @Test
    void updateRepository_withRelease_nonSystemRepo_throws() {
        assertThrows(EasyCoreException.class, () -> installer.updateRepository(REPO_CODE, "v1.0.0", true));
    }
}

