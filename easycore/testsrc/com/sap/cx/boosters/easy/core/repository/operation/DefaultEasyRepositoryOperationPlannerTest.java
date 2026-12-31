/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.operation;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionContentChecker;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionPrerequisitesChecker;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.extension.impl.DefaultEasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.operation.impl.DefaultEasyRepositoryOperationPlanner;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.SortParameters;
import jakarta.validation.ValidationException;
import org.apache.commons.configuration2.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum.INSTALL_REPOSITORY;
import static com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum.REINSTALL_REPOSITORY;
import static com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum.UNINSTALL_REPOSITORY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
@DisplayName("DefaultEasyRepositoryOperationPlanner Tests")
class DefaultEasyRepositoryOperationPlannerTest {

    private static final String GROUP = "com.example";

    private final EasyEventService eventService = mock(EasyEventService.class);
    private final Configuration configuration = mock(Configuration.class);
    private final EasyExtensionContentChecker contentChecker = mock(EasyExtensionContentChecker.class);
    private final EasyExtensionPrerequisitesChecker prerequisitesChecker = mock(EasyExtensionPrerequisitesChecker.class);
    private final List<EasyExtensionModel> installed = new ArrayList<>();
    private final EasyRepositoryModel repository = repository(EasyRepositoryModel.class, "shop");
    private final EasyRepositoryModel otherRepository = repository(EasyRepositoryModel.class, "other");
    private final DefaultEasyRepositoryOperationPlanner planner = new DefaultEasyRepositoryOperationPlanner();

    @BeforeEach
    void setUp() {
        // The real service, because the order is its work
        final EasyExtensionDao extensionDao = mock(EasyExtensionDao.class);
        when(extensionDao.find(anyMap(), any(SortParameters.class))).thenReturn(installed);
        final DefaultEasyExtensionService extensionService = new DefaultEasyExtensionService();
        extensionService.setEasyExtensionGenericDao(extensionDao);
        final ConfigurationService configurationService = mock(ConfigurationService.class);
        when(configurationService.getConfiguration()).thenReturn(configuration);
        planner.setEasyExtensionService(extensionService);
        planner.setEasyEventService(eventService);
        planner.setEasyExtensionContentChecker(contentChecker);
        planner.setEasyExtensionPrerequisitesChecker(prerequisitesChecker);
        planner.setConfigurationService(configurationService);
    }

    @ParameterizedTest
    @EnumSource(value = EasyEventTypeEnum.class, names = {"INSTALL_REPOSITORY", "REINSTALL_REPOSITORY", "UNINSTALL_REPOSITORY"})
    @DisplayName("Without the switch of the repository nothing is possible")
    void switchedOff(final EasyEventTypeEnum type) {
        extension(repository, "a", true);
        extension(repository, "b", false);
        // Repositories from before the switch have no value
        when(repository.getBulkOperationsEnabled()).thenReturn(null);

        final EasyRepositoryOperationPlan plan = planner.plan(repository, type);

        assertEquals(List.of(), plan.extensions());
        assertEquals(1, plan.messages().size());
        assertTrue(plan.messages().getFirst().contains("switched off for repository 'shop'"));
    }

    @Test
    @DisplayName("An event type for one extension is refused")
    void otherType() {
        assertThrows(IllegalArgumentException.class, () -> planner.plan(repository, EasyEventTypeEnum.INSTALL_EXTENSION));
    }

    @Test
    @DisplayName("Installation: only what is missing or has a newer revision, required extensions first")
    void install() {
        extension(repository, "a-top", false, GROUP + ":m-middle", "z-base");
        extension(repository, "m-middle", false, "z-base");
        extension(repository, "z-base", false);
        extension(repository, "current", true);
        newerRevision(extension(repository, "old", true, "z-base"));
        when(extension(repository, "gone", false).getOrphaned()).thenReturn(true);

        assertPlan(INSTALL_REPOSITORY, "z-base", "old", "m-middle", "a-top");
    }

    @Test
    @DisplayName("Reload and uninstallation: all installed ones, in opposite order")
    void reloadAndUninstall() {
        extension(repository, "top", true, "middle");
        extension(repository, "middle", true, GROUP + ":base");
        extension(repository, "base", true);
        extension(repository, "missing", false);
        extension(otherRepository, "foreign", true);

        assertPlan(REINSTALL_REPOSITORY, "base", "middle", "top");
        assertPlan(UNINSTALL_REPOSITORY, "top", "middle", "base");
    }

    @Test
    @DisplayName("An extension of another repository between two extensions counts for the order")
    void orderThroughOtherRepository() {
        extension(repository, "a", true, "bridge");
        extension(otherRepository, "bridge", true, "b");
        extension(repository, "b", true);

        assertPlan(REINSTALL_REPOSITORY, "b", "a");
    }

    @Test
    @DisplayName("Installation: a required extension that is not there is a problem, an installed one of another repository is fine")
    void missingExtension() {
        extension(otherRepository, "foreign", true);
        extension(repository, "a", false, "foreign", GROUP + ":unknown");

        assertProblems(INSTALL_REPOSITORY, "Extension 'a' requires 'com.example:unknown', which is not installed and not part of this installation.");
    }

    @Test
    @DisplayName("Installation: an extension that is left out takes its problems with it")
    void excludedExtension() {
        extension(repository, "a", false, "foreign");
        newerRevision(extension(repository, "b", true));
        extension(repository, "c", false, "b");
        assertProblems(INSTALL_REPOSITORY, "Extension 'a' requires 'foreign', which is not installed and not part of this installation.");

        // The installed version of b is enough for c
        final EasyRepositoryOperationPlan plan = planner.plan(repository, INSTALL_REPOSITORY, Set.of("a", "b"));

        assertEquals(List.of("c"), plan.extensions().stream().map(EasyExtensionModel::getId).toList());
        assertEquals(List.of(), plan.messages());
    }

    @Test
    @DisplayName("Installation: an extension can't be left out if another one requires it, or if there is none with this id")
    void excludedExtensionIsNeededOrUnknown() {
        extension(repository, "base", false);
        extension(repository, "top", false, "base");

        assertEquals(List.of("Extension 'bse' can't be left out, because repository 'shop' does not have it.",
                        "Extension 'top' requires 'base', which is not installed and not part of this installation."),
                planner.plan(repository, INSTALL_REPOSITORY, Set.of("base", "bse")).messages());
    }

    @Test
    @DisplayName("Each problem names the extension that has it, and none if it is a problem of the whole action")
    void extensionOfAProblem() {
        extension(repository, "base", false);
        extension(repository, "top", false, "base");

        assertEquals(Arrays.asList(null, "top"), planner.plan(repository, INSTALL_REPOSITORY, Set.of("base", "unknown")).problems().stream()
                .map(EasyRepositoryOperationProblem::extensionId).toList());
    }

    @Test
    @DisplayName("Extensions can only be left out of an installation")
    void excludedExtensionOfOtherActions() {
        extension(repository, "a", true);
        final Set<String> excluded = Set.of("a");
        assertThrows(IllegalArgumentException.class, () -> planner.plan(repository, UNINSTALL_REPOSITORY, excluded));
        assertThrows(IllegalArgumentException.class, () -> planner.plan(repository, REINSTALL_REPOSITORY, excluded));
    }

    @Test
    @DisplayName("Installation: wrong files of one extension are found before any is installed")
    void wrongFiles() {
        extension(repository, "a", false);
        final EasyExtensionModel wrong = extension(repository, "b", false);
        doThrow(new ValidationException("wrong type code.")).when(contentChecker).check(wrong);

        assertProblems(INSTALL_REPOSITORY, "Extension 'b': wrong type code.");
        assertEquals(List.of(), planner.plan(repository, INSTALL_REPOSITORY, Set.of("b")).messages());
    }

    @Test
    @DisplayName("Installation: what the system does not have is found before any is installed")
    void systemProblems() {
        extension(repository, "a", false);
        final EasyExtensionModel wrong = extension(repository, "b", false);
        when(prerequisitesChecker.findSystemProblems(wrong)).thenReturn(List.of("Wrong version."));

        assertProblems(INSTALL_REPOSITORY, "Extension 'b': Wrong version.");
    }

    @Test
    @DisplayName("Extensions that require each other are a problem")
    void cycle() {
        extension(repository, "a", false, "b");
        extension(repository, "b", false, "a");

        assertProblems(INSTALL_REPOSITORY, "Extension 'b' requires 'a', but this one also requires 'b'.");
    }

    @Test
    @DisplayName("Installation: all configuration problems are named")
    void configuration() {
        final EasyExtensionModel first = extension(repository, "a", false);
        final EasyExtensionModel second = extension(repository, "b", false);
        doThrow(new IllegalArgumentException("needed")).when(eventService).validateConfiguration(first);
        doThrow(new IllegalArgumentException("wrong")).when(eventService).validateConfiguration(second);

        assertProblems(INSTALL_REPOSITORY, "Extension 'a': needed.", "Extension 'b': wrong.");
    }

    @Test
    @DisplayName("Uninstallation: an installed extension of another repository that requires one is a problem")
    void dependentInOtherRepository() {
        extension(repository, "base", true);
        extension(otherRepository, "foreign", true, "base");

        assertProblems(UNINSTALL_REPOSITORY, "Extension 'foreign' of repository 'other' is installed and requires 'base'.");
        assertPlan(REINSTALL_REPOSITORY, "base");
    }

    @Test
    @DisplayName("Uninstallation: a locked system repository is a problem")
    void systemRepository() {
        final EasySystemGitRepositoryModel system = repository(EasySystemGitRepositoryModel.class, "system");
        extension(system, "core", true);
        when(configuration.getBoolean(eq(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED), eq(true))).thenReturn(true);

        assertEquals(1, planner.plan(system, UNINSTALL_REPOSITORY).messages().size());
        assertEquals(0, planner.plan(system, REINSTALL_REPOSITORY).messages().size());

        when(configuration.getBoolean(eq(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED), eq(true))).thenReturn(false);
        assertEquals(0, planner.plan(system, UNINSTALL_REPOSITORY).messages().size());
    }

    private void assertPlan(final EasyEventTypeEnum type, final String... ids) {
        final EasyRepositoryOperationPlan plan = planner.plan(repository, type);
        assertEquals(List.of(), plan.messages());
        assertEquals(List.of(ids), plan.extensions().stream().map(EasyExtensionModel::getId).toList());
    }

    private void assertProblems(final EasyEventTypeEnum type, final String... problems) {
        assertEquals(List.of(problems), planner.plan(repository, type).messages());
    }

    private static <T extends EasyRepositoryModel> T repository(final Class<T> type, final String code) {
        final T repository = mock(type);
        when(repository.getCode()).thenReturn(code);
        when(repository.getBulkOperationsEnabled()).thenReturn(true);
        when(repository.getExtensions()).thenReturn(new HashSet<>());
        return repository;
    }

    private EasyExtensionModel extension(final EasyRepositoryModel repository, final String id, final boolean isInstalled, final String... required) {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getGroupId()).thenReturn(GROUP);
        when(extension.getId()).thenReturn(id);
        when(extension.getInstalled()).thenReturn(isInstalled);
        when(extension.getRepository()).thenReturn(repository);
        when(extension.getRequires()).thenReturn(Map.of(ExtensionDependencyType.EASY, Set.of(required)));
        when(extension.getRevision()).thenReturn(Map.of(ExtensionVersionType.INSTALLED, "1", ExtensionVersionType.AVAILABLE, "1"));
        repository.getExtensions().add(extension);
        if (isInstalled) {
            installed.add(extension);
        }
        return extension;
    }

    private static void newerRevision(final EasyExtensionModel extension) {
        when(extension.getRevision()).thenReturn(Map.of(ExtensionVersionType.INSTALLED, "1", ExtensionVersionType.AVAILABLE, "2"));
    }

}
