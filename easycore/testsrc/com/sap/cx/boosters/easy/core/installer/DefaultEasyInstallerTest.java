/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.installer;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionContentChecker;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionPrerequisitesChecker;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.installer.impl.DefaultEasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlan;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlanner;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationProblem;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import jakarta.validation.ValidationException;
import org.apache.commons.configuration2.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

    @Mock
    private EasyRepositoryOperationPlanner easyRepositoryOperationPlanner;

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
    void updateRepository_sync_processesEventSynchronouslyAndReturnsCode() throws EasyCoreException {
        when(easyEventService.createEvent(repositoryModel, EasyEventTypeEnum.UPDATE_REPOSITORY))
                .thenReturn(eventModel);

        String result = installer.updateRepository(REPO_CODE, false);

        assertEquals(EVENT_CODE, result);
        verify(easyEventProcessor).processSynchronously(eventModel);
        verify(easyEventProcessor, never()).process(any());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void updateRepository_withAsyncFlag_routesCorrectly(boolean async) throws EasyCoreException {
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

    static Stream<Arguments> reasonsOfAFailedUpdate() {
        return Stream.of(
                Arguments.of("branch 'main' does not exist in Git.", "branch 'main' does not exist in Git."),
                Arguments.of("https://git-user@example.com/shop.git: 500 Server Error", "https://example.com/shop.git: 500 Server Error"),
                Arguments.of("https://git-user:s3cr+t@example.com/shop.git?token=abc: failed", "https://example.com/shop.git failed"),
                Arguments.of("git-user with s3cr+t was refused by git", "*** with *** was refused by git"),
                Arguments.of("key=xs3cr+tx of git-users", "key=x***x of git-users"),
                Arguments.of("easy.json is not valid\n at line 1", "easy.json is not valid"),
                Arguments.of("x".repeat(1000), "x".repeat(297) + "..."),
                Arguments.of(null, "The repository could not be updated. See the log of event 'EVT-001'."));
    }

    @ParameterizedTest
    @MethodSource("reasonsOfAFailedUpdate")
    void updateRepository_sync_failureHasAShortReasonWithoutLoginOrSecret(String message, String expected) {
        when(systemRepositoryModel.getLogin()).thenReturn("git-user");
        when(systemRepositoryModel.getSecret()).thenReturn("s3cr+t");
        when(easyRepositoryService.getRepositoryByCode(REPO_CODE)).thenReturn(systemRepositoryModel);
        when(easyEventService.createEvent(systemRepositoryModel, EasyEventTypeEnum.UPDATE_REPOSITORY)).thenReturn(eventModel);
        doThrow(new EasySystemException(message)).when(easyEventProcessor).processSynchronously(eventModel);

        final EasyCoreException failure = assertThrows(EasyCoreException.class, () -> installer.updateRepository(REPO_CODE, null, false));

        assertEquals(expected, failure.getMessage());
        assertEquals(EVENT_CODE, failure.getEventId());
        assertNull(failure.getCause());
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

    @ParameterizedTest(name = "cluster {0}, group {1}, initializing {2}, async {3}: done asynchronously = {4}")
    @CsvSource({"true, worker, false, false, true", "true, worker, false, true, true", "true, integration, false, true, true",
            "true, integration, false, false, false", "true, worker, true, false, false", "false, worker, false, false, false"})
    void install_startsOnMasterNode(boolean cluster, String group, boolean initialization, boolean async, boolean expectedAsync) throws EasyCoreException {
        when(clusterService.isClusteringEnabled()).thenReturn(cluster);
        when(clusterService.getClusterGroups()).thenReturn(Set.of("other", group));
        initializing = initialization;
        when(easyEventService.createEvent(extensionModel, EasyEventTypeEnum.INSTALL_EXTENSION)).thenReturn(eventModel);

        assertEquals(EVENT_CODE, installer.install(REPO_CODE, EXTENSION_ID, null, async));

        verify(easyEventProcessor, times(expectedAsync ? 1 : 0)).process(eventModel);
        verify(easyEventProcessor, times(expectedAsync ? 0 : 1)).processSynchronously(eventModel);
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

    // ── all extensions of a repository ────────────────────────────────────

    private void planned(final EasyEventTypeEnum type, final List<EasyExtensionModel> extensions, final List<String> problems) {
        when(easyRepositoryOperationPlanner.plan(eq(repositoryModel), eq(type), any())).thenReturn(new EasyRepositoryOperationPlan(extensions, problems.stream().map(problem -> new EasyRepositoryOperationProblem(null, problem)).toList()));
        when(easyEventService.createRepositoryOperationEvent(any(), any(), any())).thenReturn(eventModel);
    }

    @ParameterizedTest(name = "async {0}, cluster {1}, node group {2}: processed asynchronously = {3}")
    @CsvSource({"true, false, any, true", "false, false, any, false", "false, true, integration, false", "false, true, backgroundProcessing, true"})
    void reinstallRepository_onlySynchronousOnMasterNode(boolean async, boolean cluster, String group, boolean expected) throws EasyCoreException {
        when(clusterService.isClusteringEnabled()).thenReturn(cluster);
        when(clusterService.getClusterGroups()).thenReturn(Set.of(group));
        planned(EasyEventTypeEnum.REINSTALL_REPOSITORY, List.of(extensionModel), List.of());

        assertEquals(EVENT_CODE, installer.reinstallRepository(REPO_CODE, async));

        verify(easyEventService).createRepositoryOperationEvent(repositoryModel, EasyEventTypeEnum.REINSTALL_REPOSITORY, List.of(EXTENSION_ID));
        verify(easyEventProcessor, times(expected ? 1 : 0)).process(eventModel);
        verify(easyEventProcessor, times(expected ? 0 : 1)).processSynchronously(eventModel);
    }

    @Test
    void uninstallRepository_withProblems_changesNothing() {
        planned(EasyEventTypeEnum.UNINSTALL_REPOSITORY, List.of(extensionModel), List.of("First.", "Second."));

        final EasyCoreException exception = assertThrows(EasyCoreException.class, () -> installer.uninstallRepository(REPO_CODE, true));

        assertEquals("First. Second.", exception.getMessage());
        verifyNoInteractions(easyEventService, easyEventProcessor);
    }

    @Test
    void installRepository_savesOnlyConfigurationsThatAreUsed() throws EasyCoreException {
        final EasyExtensionModel current = mock(EasyExtensionModel.class);
        when(current.getId()).thenReturn("current");
        when(repositoryModel.getExtensions()).thenReturn(Set.of(extensionModel, current));
        when(easyRepositoryOperationPlanner.isInstallationNeeded(extensionModel)).thenReturn(true);
        planned(EasyEventTypeEnum.INSTALL_REPOSITORY, List.of(extensionModel), List.of());

        installer.installRepository(REPO_CODE, Map.of(EXTENSION_ID, Map.of("key", "value"), "current", Map.of("key", "other")), false);

        final var order = inOrder(easyExtensionService, easyRepositoryOperationPlanner);
        order.verify(easyExtensionService).saveExtensionConfiguration(extensionModel, Map.of("key", "value"));
        order.verify(easyRepositoryOperationPlanner).plan(repositoryModel, EasyEventTypeEnum.INSTALL_REPOSITORY, Set.of());
        verify(easyExtensionService, never()).saveExtensionConfiguration(eq(current), any());
    }

    @Test
    void installRepository_leavesOutExtensions() throws EasyCoreException {
        when(repositoryModel.getExtensions()).thenReturn(Set.of(extensionModel));
        when(easyRepositoryOperationPlanner.isInstallationNeeded(extensionModel)).thenReturn(true);
        planned(EasyEventTypeEnum.INSTALL_REPOSITORY, List.of(), List.of());

        installer.installRepository(REPO_CODE, Map.of(EXTENSION_ID, Map.of("key", "value")), Set.of(EXTENSION_ID), true);

        verify(easyRepositoryOperationPlanner).plan(repositoryModel, EasyEventTypeEnum.INSTALL_REPOSITORY, Set.of(EXTENSION_ID));
        verifyNoInteractions(easyExtensionService);
    }

    @Test
    void checkInstallation_namesAllReasonsWithoutAnEvent() {
        final EasyExtensionContentChecker contentChecker = mock(EasyExtensionContentChecker.class);
        final EasyExtensionPrerequisitesChecker prerequisitesChecker = mock(EasyExtensionPrerequisitesChecker.class);
        installer.setEasyExtensionContentChecker(contentChecker);
        installer.setEasyExtensionPrerequisitesChecker(prerequisitesChecker);
        when(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID)).thenReturn(extensionModel);
        assertDoesNotThrow(() -> installer.checkInstallation(REPO_CODE, EXTENSION_ID));

        when(prerequisitesChecker.findSystemProblems(extensionModel)).thenReturn(List.of("Wrong version."));
        when(prerequisitesChecker.findMissingExtensions(extensionModel)).thenReturn(List.of("No base."));
        doThrow(new ValidationException("Wrong files.")).when(contentChecker).check(extensionModel);

        assertEquals("Wrong version. No base. Wrong files.", assertThrows(ValidationException.class, () -> installer.checkInstallation(REPO_CODE, EXTENSION_ID)).getMessage());
        verifyNoInteractions(easyEventService, easyEventProcessor);
    }

    @Test
    void checkUninstallation_refusesARequiredOrLockedExtensionWithoutAnEvent() {
        final EasyExtensionPrerequisitesChecker prerequisitesChecker = mock(EasyExtensionPrerequisitesChecker.class);
        installer.setEasyExtensionPrerequisitesChecker(prerequisitesChecker);
        when(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID)).thenReturn(extensionModel);
        assertDoesNotThrow(() -> installer.checkUninstallation(REPO_CODE, EXTENSION_ID));

        when(prerequisitesChecker.findDependentProblems(extensionModel)).thenReturn(List.of("Required by 'top'."));

        assertEquals("Required by 'top'.", assertThrows(ValidationException.class, () -> installer.checkUninstallation(REPO_CODE, EXTENSION_ID)).getMessage());
        verifyNoInteractions(easyEventService, easyEventProcessor);
    }

    @Test
    void installRepository_unknownExtensionOrSwitchedOff_savesNothing() throws EasyCoreException {
        when(repositoryModel.getExtensions()).thenReturn(Set.of(extensionModel));
        final Map<String, Map<String, Object>> unknown = Map.of("unknown", Map.of(), EXTENSION_ID, Map.of("key", "value"));
        assertThrows(EasyCoreException.class, () -> installer.installRepository(REPO_CODE, unknown, true));

        doThrow(new EasyCoreException("off")).when(easyRepositoryOperationPlanner).assertAllowed(repositoryModel);
        final Map<String, Map<String, Object>> known = Map.of(EXTENSION_ID, Map.of("key", "value"));
        assertThrows(EasyCoreException.class, () -> installer.installRepository(REPO_CODE, known, true));

        verifyNoInteractions(easyExtensionService, easyEventProcessor);
    }
}
