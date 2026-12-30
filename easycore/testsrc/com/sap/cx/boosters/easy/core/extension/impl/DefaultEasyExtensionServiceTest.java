package com.sap.cx.boosters.easy.core.extension.impl;

import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.internal.dao.SortParameters;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultEasyExtensionService dependency ordering Tests")
class DefaultEasyExtensionServiceTest {

    private static final String GROUP = "com.sap.cx.boosters.easy";

    @InjectMocks
    private DefaultEasyExtensionService easyExtensionService;

    @Mock
    private EasyExtensionDao easyExtensionGenericDao;

    private EasyExtensionModel extension(String id, Set<String> easyRequires) {
        final EasyExtensionModel model = org.mockito.Mockito.mock(EasyExtensionModel.class);
        lenient().when(model.getGroupId()).thenReturn(GROUP);
        lenient().when(model.getId()).thenReturn(id);
        lenient().when(model.getRequires()).thenReturn(
                easyRequires == null ? Map.of() : Map.of(ExtensionDependencyType.EASY, easyRequires));
        return model;
    }

    private void mockDaoReturns(List<EasyExtensionModel> extensions) {
        when(easyExtensionGenericDao.find(anyMap(), any(SortParameters.class))).thenReturn(extensions);
    }

    @Test
    @DisplayName("Dependency is loaded before its dependent even when priority order is reversed")
    void dependencyLoadedBeforeDependent() {
        // metamask (returned first by priority) requires coin-api (returned second by priority)
        final EasyExtensionModel metamask = extension("metamask", Set.of(GROUP + ":coin-api"));
        final EasyExtensionModel coinApi = extension("coin-api", null);
        mockDaoReturns(List.of(metamask, coinApi));

        final List<EasyExtensionModel> ordered = easyExtensionService.getInstalledExtensions();

        assertEquals(List.of(coinApi, metamask), ordered, "coin-api must be loaded before metamask");
    }

    @Test
    @DisplayName("Dependency declared with plain id (without groupId) is also honoured")
    void dependencyByPlainIdHonoured() {
        final EasyExtensionModel metamask = extension("metamask", Set.of("coin-api"));
        final EasyExtensionModel coinApi = extension("coin-api", null);
        mockDaoReturns(List.of(metamask, coinApi));

        final List<EasyExtensionModel> ordered = easyExtensionService.getInstalledExtensions();

        assertEquals(List.of(coinApi, metamask), ordered);
    }

    @Test
    @DisplayName("Priority order is preserved between unrelated extensions")
    void unrelatedExtensionsKeepPriorityOrder() {
        final EasyExtensionModel first = extension("alpha", null);
        final EasyExtensionModel second = extension("beta", null);
        mockDaoReturns(List.of(first, second));

        final List<EasyExtensionModel> ordered = easyExtensionService.getInstalledExtensions();

        assertEquals(List.of(first, second), ordered);
    }

    @Test
    @DisplayName("Transitive dependencies are ordered before their dependents")
    void transitiveDependenciesOrdered() {
        final EasyExtensionModel metamask = extension("metamask", Set.of(GROUP + ":coin-api"));
        final EasyExtensionModel coinApi = extension("coin-api", Set.of(GROUP + ":coin-core"));
        final EasyExtensionModel coinCore = extension("coin-core", null);
        // Priority order deliberately reversed against dependency order.
        mockDaoReturns(List.of(metamask, coinApi, coinCore));

        final List<EasyExtensionModel> ordered = easyExtensionService.getInstalledExtensions();

        assertEquals(List.of(coinCore, coinApi, metamask), ordered);
    }

    @Test
    @DisplayName("Dependents are found directly and through others, each after the extensions that it requires")
    void installedDependents() {
        final EasyExtensionModel report = extension("report", Set.of("stripe"));
        final EasyExtensionModel stripe = extension("stripe", Set.of(GROUP + ":connector"));
        final EasyExtensionModel labels = extension("labels", Set.of("connector"));
        final EasyExtensionModel connector = extension("connector", Set.of(GROUP + ":base"));
        final EasyExtensionModel base = extension("base", null);
        final EasyExtensionModel other = extension("other", null);
        mockDaoReturns(List.of(report, stripe, labels, other, connector, base));

        assertEquals(List.of(stripe, report, labels), easyExtensionService.getInstalledDependents(connector));
        assertEquals(List.of(), easyExtensionService.getInstalledDependents(other));
    }

    @Test
    @DisplayName("Dependents that require each other are found once, without the extension itself")
    void installedDependentsWithCycle() {
        final EasyExtensionModel a = extension("a", Set.of(GROUP + ":b"));
        final EasyExtensionModel b = extension("b", Set.of(GROUP + ":a"));
        mockDaoReturns(List.of(a, b));

        assertEquals(List.of(b), easyExtensionService.getInstalledDependents(a));
    }

    @Test
    @DisplayName("Cyclic dependencies do not break ordering and all extensions are returned")
    void cyclicDependenciesHandledGracefully() {
        final EasyExtensionModel a = extension("a", Set.of(GROUP + ":b"));
        final EasyExtensionModel b = extension("b", Set.of(GROUP + ":a"));
        mockDaoReturns(List.of(a, b));

        final List<EasyExtensionModel> ordered = easyExtensionService.getInstalledExtensions();

        assertEquals(2, ordered.size());
        assertTrue(ordered.containsAll(List.of(a, b)));
    }
}

