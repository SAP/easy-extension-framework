/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.administration;

import com.sap.cx.boosters.easy.core.administration.impl.DefaultEasyAdministrationService;
import com.sap.cx.boosters.easy.core.data.EasyRepositoryOperationPlanData;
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
    private final DefaultEasyAdministrationService service = new DefaultEasyAdministrationService();

    @BeforeEach
    void setUp() {
        service.setEasyRepositoryService(easyRepositoryService);
        service.setEasyRepositoryOperationPlanner(planner);
        service.setEasyInstaller(easyInstaller);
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

    private static EasyExtensionModel extension(final String id, final boolean installed) {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getId()).thenReturn(id);
        when(extension.getInstalled()).thenReturn(installed);
        when(extension.getVersion()).thenReturn(VERSIONS);
        return extension;
    }
}
