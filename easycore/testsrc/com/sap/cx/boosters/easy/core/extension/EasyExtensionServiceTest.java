package com.sap.cx.boosters.easy.core.extension;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.extension.impl.DefaultEasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.exceptions.AmbiguousIdentifierException;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.internal.dao.SortParameters;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;
import java.util.function.BiFunction;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultEasyExtensionService Tests")
class EasyExtensionServiceTest {

    private static final String TEST_REPO   = "test-repository";
    private static final String TEST_EXT_ID = "test";

    @InjectMocks
    private DefaultEasyExtensionService easyExtensionService;

    @Mock
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    @Mock
    private EasyExtensionDao easyExtensionGenericDao;

    @Mock
    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    @Mock
    private EasyRepositoryModel repository;

    @Mock
    private EasyExtensionModel extensionModel;

    @Mock
    private EasyExtension extension;

    // =========================================================================
    // Shared method references used as @ParameterizedTest arguments
    // =========================================================================

    /** Supplies both lookup methods under test as BiFunction arguments. */
    static Stream<Arguments> lookupMethods() {
        return Stream.of(
                Arguments.of(
                        (BiFunction<EasyExtensionService, String[], Object>)
                                (svc, args) -> svc.getExtensionByRepositoryCodeAndExtensionId(args[0], args[1]),
                        "getExtensionByRepositoryCodeAndExtensionId"),
                Arguments.of(
                        (BiFunction<EasyExtensionService, String[], Object>)
                                (svc, args) -> svc.getExtensionForRepositoryCodeAndExtensionId(args[0], args[1]),
                        "getExtensionForRepositoryCodeAndExtensionId")
        );
    }

    // =========================================================================
    // Setup
    // =========================================================================

    @BeforeEach
    void setUp() {
        // converter stub used only by getExtensionByRepositoryCodeAndExtensionId happy-path
        lenient().when(extensionModelToEntityConverter.convert(extensionModel)).thenReturn(extension);
    }

    // =========================================================================
    // Null guards — parameterized across both methods
    // =========================================================================

    @ParameterizedTest(name = "{1}: (null, null) → IllegalArgumentException")
    @MethodSource("lookupMethods")
    @DisplayName("Both methods throw IllegalArgumentException when both arguments are null")
    void lookup_bothArgsNull_throwsIllegalArgument(
            final BiFunction<EasyExtensionService, String[], Object> method,
            final String methodName) {

        assertThrows(IllegalArgumentException.class,
                () -> method.apply(easyExtensionService, new String[]{null, null}));
    }

    @ParameterizedTest(name = "{1}: (null, extensionId) → IllegalArgumentException")
    @MethodSource("lookupMethods")
    @DisplayName("Both methods throw IllegalArgumentException when repoCode is null")
    void lookup_nullRepoCode_throwsIllegalArgument(
            final BiFunction<EasyExtensionService, String[], Object> method,
            final String methodName) {

        assertThrows(IllegalArgumentException.class,
                () -> method.apply(easyExtensionService, new String[]{null, "demo"}));
    }

    @ParameterizedTest(name = "{1}: (repoCode, null) → IllegalArgumentException")
    @MethodSource("lookupMethods")
    @DisplayName("Both methods throw IllegalArgumentException when extensionId is null")
    void lookup_nullExtensionId_throwsIllegalArgument(
            final BiFunction<EasyExtensionService, String[], Object> method,
            final String methodName) {

        assertThrows(IllegalArgumentException.class,
                () -> method.apply(easyExtensionService, new String[]{TEST_REPO, null}));
    }

    // =========================================================================
    // Repository result edge-cases — parameterized across both methods
    // =========================================================================

    @ParameterizedTest(name = "{1}: no repositories → UnknownIdentifierException")
    @MethodSource("lookupMethods")
    @DisplayName("Both methods throw UnknownIdentifierException when no repository matches repoCode")
    void lookup_noRepositoryFound_throwsUnknownIdentifier(
            final BiFunction<EasyExtensionService, String[], Object> method,
            final String methodName) {

        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, TEST_REPO)))
                .thenReturn(Collections.emptyList());

        assertThrows(UnknownIdentifierException.class,
                () -> method.apply(easyExtensionService, new String[]{TEST_REPO, TEST_EXT_ID}));
    }

    @ParameterizedTest(name = "{1}: multiple repositories → AmbiguousIdentifierException")
    @MethodSource("lookupMethods")
    @DisplayName("Both methods throw AmbiguousIdentifierException when multiple repositories match repoCode")
    void lookup_multipleRepositoriesFound_throwsAmbiguousIdentifier(
            final BiFunction<EasyExtensionService, String[], Object> method,
            final String methodName) {

        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, TEST_REPO)))
                .thenReturn(Arrays.asList(repository, repository));

        assertThrows(AmbiguousIdentifierException.class,
                () -> method.apply(easyExtensionService, new String[]{TEST_REPO, TEST_EXT_ID}));
    }

    // =========================================================================
    // Extension result edge-cases — parameterized across both methods
    // =========================================================================

    @ParameterizedTest(name = "{1}: no extensions found → UnknownIdentifierException")
    @MethodSource("lookupMethods")
    @DisplayName("Both methods throw UnknownIdentifierException when no extension matches in the repository")
    void lookup_noExtensionFound_throwsUnknownIdentifier(
            final BiFunction<EasyExtensionService, String[], Object> method,
            final String methodName) {

        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, TEST_REPO)))
                .thenReturn(Collections.singletonList(repository));
        when(easyExtensionGenericDao.find(extensionParams(repository)))
                .thenReturn(Collections.emptyList());

        assertThrows(UnknownIdentifierException.class,
                () -> method.apply(easyExtensionService, new String[]{TEST_REPO, TEST_EXT_ID}));
    }

    @ParameterizedTest(name = "{1}: multiple extensions found → AmbiguousIdentifierException")
    @MethodSource("lookupMethods")
    @DisplayName("Both methods throw AmbiguousIdentifierException when multiple extensions match in the repository")
    void lookup_multipleExtensionsFound_throwsAmbiguousIdentifier(
            final BiFunction<EasyExtensionService, String[], Object> method,
            final String methodName) {

        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, TEST_REPO)))
                .thenReturn(Collections.singletonList(repository));
        when(easyExtensionGenericDao.find(extensionParams(repository)))
                .thenReturn(Arrays.asList(extensionModel, extensionModel));

        assertThrows(AmbiguousIdentifierException.class,
                () -> method.apply(easyExtensionService, new String[]{TEST_REPO, TEST_EXT_ID}));
    }

    // =========================================================================
    // Happy path — single result
    // =========================================================================

    @Test
    @DisplayName("getExtensionByRepositoryCodeAndExtensionId returns non-null EasyExtension domain object")
    void getExtensionByRepositoryCodeAndExtensionId_happyPath_returnsExtension() {
        stubSingleResult();

        final EasyExtension result =
                easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(TEST_REPO, TEST_EXT_ID);

        assertNotNull(result, "Returned EasyExtension must not be null");
        verify(extensionModelToEntityConverter, times(1)).convert(extensionModel);
    }

    @Test
    @DisplayName("getExtensionForRepositoryCodeAndExtensionId returns the expected EasyExtensionModel")
    void getExtensionForRepositoryCodeAndExtensionId_happyPath_returnsModel() {
        stubSingleResult();

        final EasyExtensionModel result =
                easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(TEST_REPO, TEST_EXT_ID);

        assertNotNull(result, "Returned EasyExtensionModel must not be null");
        assertEquals(extensionModel, result);
    }

    // =========================================================================
    // getInstalledExtensions
    // =========================================================================

    @Test
    @DisplayName("getInstalledExtensions returns a non-empty list when extensions are installed")
    void getInstalledExtensions_withResults_returnsNonEmptyList() {
        when(easyExtensionGenericDao.find(anyMap(), any(SortParameters.class)))
                .thenReturn(Collections.singletonList(extensionModel));

        final List<EasyExtensionModel> result = easyExtensionService.getInstalledExtensions();

        assertNotNull(result);
        assertFalse(result.isEmpty(), "Expected at least one installed extension");
        assertEquals(1, result.size());
        assertEquals(extensionModel, result.getFirst());
    }

    @Test
    @DisplayName("getInstalledExtensions returns an empty list when no extensions are installed")
    void getInstalledExtensions_noResults_returnsEmptyList() {
        when(easyExtensionGenericDao.find(anyMap(), any(SortParameters.class)))
                .thenReturn(Collections.emptyList());

        final List<EasyExtensionModel> result = easyExtensionService.getInstalledExtensions();

        assertNotNull(result);
        assertTrue(result.isEmpty(), "Expected empty list when no extensions are installed");
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    /** Stubs repository + extension DAO to return a single matching result. */
    private void stubSingleResult() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, TEST_REPO)))
                .thenReturn(Collections.singletonList(repository));
        when(easyExtensionGenericDao.find(extensionParams(repository)))
                .thenReturn(Collections.singletonList(extensionModel));
    }

    /** Builds the parameter map used by both lookup methods. */
    private static Map<String, Object> extensionParams(final EasyRepositoryModel repo) {
        final Map<String, Object> params = new HashMap<>();
        params.put(EasyExtensionModel.REPOSITORY, repo);
        params.put(EasyExtensionModel.ID, EasyExtensionServiceTest.TEST_EXT_ID);
        return params;
    }
}
