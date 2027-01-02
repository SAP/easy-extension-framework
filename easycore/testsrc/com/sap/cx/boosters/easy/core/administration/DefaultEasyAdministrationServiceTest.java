/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.administration;

import com.sap.cx.boosters.easy.core.administration.impl.DefaultEasyAdministrationService;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyExtensionOperationPlanData;
import com.sap.cx.boosters.easy.core.data.EasyRepositoryOperationPlanData;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionPrerequisitesChecker;
import com.sap.cx.boosters.easy.core.exception.EasyProblemsException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlan;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlanner;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationProblem;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
class DefaultEasyAdministrationServiceTest {

    private static final Map<ExtensionVersionType, String> VERSIONS = Map.of(ExtensionVersionType.INSTALLED, "1.0", ExtensionVersionType.AVAILABLE, "1.1");

    private final EasyRepositoryService easyRepositoryService = mock(EasyRepositoryService.class);
    private final EasyRepositoryOperationPlanner planner = mock(EasyRepositoryOperationPlanner.class);
    private final EasyInstaller easyInstaller = mock(EasyInstaller.class);
    private final EasyExtensionService easyExtensionService = mock(EasyExtensionService.class);
    private final EasyExtensionPrerequisitesChecker prerequisitesChecker = mock(EasyExtensionPrerequisitesChecker.class);
    private final EasyCoreHelper easyCoreHelper = mock(EasyCoreHelper.class);
    private final DefaultEasyAdministrationService service = new DefaultEasyAdministrationService();

    @BeforeEach
    void setUp() {
        service.setEasyRepositoryService(easyRepositoryService);
        service.setEasyRepositoryOperationPlanner(planner);
        service.setEasyInstaller(easyInstaller);
        service.setEasyExtensionService(easyExtensionService);
        service.setEasyExtensionPrerequisitesChecker(prerequisitesChecker);
        service.setEasyCoreHelper(easyCoreHelper);
        service.setClusterService(mock(ClusterService.class));
        service.setImpexUninstallDirectory("impex/uninstall");
    }

    @Test
    void getPlan_hasTheVersionsAndProblemsOfEachExtension() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        final EasyExtensionModel installed = extension("a", true);
        final EasyExtensionModel uninstalled = extension("b", false);
        when(easyRepositoryService.getRepositoryByCode("repo")).thenReturn(repository);
        when(planner.plan(repository, EasyEventTypeEnum.INSTALL_REPOSITORY, Set.of("c"))).thenReturn(
                new EasyRepositoryOperationPlan(List.of(installed, uninstalled), List.of(new EasyRepositoryOperationProblem("b", "needs c"))));

        final EasyRepositoryOperationPlanData plan = service.getPlan("repo", EasyEventTypeEnum.INSTALL_REPOSITORY, Set.of("c"));

        assertEquals(List.of("a", "b"), plan.getExtensions().stream().map(extension -> extension.getId()).toList());
        assertEquals("1.0", plan.getExtensions().getFirst().getInstalledVersion());
        assertEquals("1.1", plan.getExtensions().getFirst().getAvailableVersion());
        assertEquals(List.of(), plan.getExtensions().getFirst().getProblems());
        assertNull(plan.getExtensions().getLast().getInstalledVersion());
        assertEquals(List.of("needs c"), plan.getExtensions().getLast().getProblems());
        assertEquals(1, plan.getProblems().size());
    }

    @Test
    void installExtension_checksBeforeItInstalls() throws Exception {
        final Map<String, Object> settings = Map.of("site", "electronics");
        when(easyInstaller.install("repo", "a", settings, true)).thenReturn("event");

        assertEquals("event", service.installExtension("repo", "a", settings));

        verify(easyInstaller).checkInstallation("repo", "a");
    }

    @Test
    void installExtension_withProblems_savesNoSettings() throws Exception {
        doThrow(new ValidationException("needs c")).when(easyInstaller).checkInstallation("repo", "a");

        assertThrows(ValidationException.class, () -> service.installExtension("repo", "a", Map.of()));

        verify(easyInstaller, never()).install(any(), any(), any(), anyBoolean());
    }

    @Test
    void installExtension_keepsTheSecretSettingsThatThePageDoesNotHave() throws Exception {
        final EasyExtension extension = new EasyExtension();
        extension.setConfiguration(Map.of("size", 1, "apiKey", "stored"));
        when(easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("repo", "a")).thenReturn(extension);

        service.installExtension("repo", "a", Map.of("size", 2), Set.of("apiKey"));
        service.installExtension("repo", "a", Map.of("size", 3), Set.of());

        verify(easyInstaller).install("repo", "a", Map.of("size", 2, "apiKey", "stored"), true);
        verify(easyInstaller).install("repo", "a", Map.of("size", 3), true);
    }

    @Test
    void uninstallExtension_requiredByAnother_startsNothing() throws Exception {
        when(easyInstaller.uninstall("repo", "a", true)).thenReturn("event");
        assertEquals("event", service.uninstallExtension("repo", "a"));

        doThrow(new ValidationException("'b' requires it")).when(easyInstaller).checkUninstallation("repo", "required");

        assertThrows(ValidationException.class, () -> service.uninstallExtension("repo", "required"));
        verify(easyInstaller, never()).uninstall("repo", "required", true);
    }

    @Test
    void getExtensionPlan_uninstall_namesDependentsScriptsAndNodes(@TempDir final Path directory) throws Exception {
        final EasyExtensionModel extension = extension("a", true);
        final EasyExtensionModel dependent = extension("b", true);
        when(extension.getGroovyMainPath()).thenReturn("src/main/groovy");
        final Path scripts = Files.createDirectories(directory.resolve("src/main/resources/impex/uninstall/more"));
        Files.writeString(scripts.resolve("02.impex"), "");
        Files.writeString(scripts.getParent().resolve("01.impex"), "");
        Files.writeString(scripts.getParent().resolve("readme.txt"), "");
        when(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId("repo", "a")).thenReturn(extension);
        when(easyCoreHelper.getInstallationDirectory(extension)).thenReturn(directory.toString());
        when(prerequisitesChecker.findDirectDependents(extension)).thenReturn(List.of(dependent));
        doThrow(new EasyProblemsException(List.of("locked", "'b' requires it"))).when(easyInstaller).checkUninstallation("repo", "a");

        final EasyExtensionOperationPlanData plan = service.getExtensionPlan("repo", "a", EasyEventTypeEnum.UNINSTALL_EXTENSION);

        assertEquals(List.of("b"), plan.getDependents().stream().map(other -> other.getId()).toList());
        assertEquals(List.of("locked", "'b' requires it"), plan.getProblems());
        assertEquals(List.of("01.impex", "more/02.impex"), plan.getUninstallScripts());
        assertEquals(1, plan.getNodes());
        assertNull(plan.getMasterNodeGroup());
    }

    @Test
    void getExtensionPlan_uninstall_withoutTheFilesOnThisNode_doesNotSayThatThereAreNoScripts() {
        final EasyExtensionModel extension = extension("a", true);
        when(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId("repo", "a")).thenReturn(extension);
        when(easyCoreHelper.getInstallationDirectory(extension)).thenReturn("/does/not/exist");

        assertNull(service.getExtensionPlan("repo", "a", EasyEventTypeEnum.UNINSTALL_EXTENSION).getUninstallScripts());
    }

    @Test
    void getExtensionPlan_reload_namesAllThatAreReloadedToo() {
        final EasyExtensionModel extension = extension("a", true);
        final List<EasyExtensionModel> dependents = List.of(extension("b", true), extension("c", true));
        when(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId("repo", "a")).thenReturn(extension);
        when(easyExtensionService.getInstalledDependents(extension)).thenReturn(dependents);

        final EasyExtensionOperationPlanData plan = service.getExtensionPlan("repo", "a", EasyEventTypeEnum.REINSTALL_EXTENSION);

        assertEquals(List.of("b", "c"), plan.getDependents().stream().map(other -> other.getId()).toList());
        assertEquals(List.of(), plan.getProblems());
        assertThrows(IllegalArgumentException.class, () -> service.getExtensionPlan("repo", "a", EasyEventTypeEnum.INSTALL_EXTENSION));
    }

    private static EasyExtensionModel extension(final String id, final boolean installed) {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getId()).thenReturn(id);
        when(extension.getInstalled()).thenReturn(installed);
        when(extension.getVersion()).thenReturn(VERSIONS);
        return extension;
    }
}
