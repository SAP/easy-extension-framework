/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.dao.impl;

import com.sap.cx.boosters.easyrest.dao.EasyRestDao;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for {@link EasyRestDao} / {@link EasyRestDaoImpl}.
 * <p>
 * Exercises all three DAO methods against the live {@code FlexibleSearchService}:
 * <ul>
 *   <li>{@code findAllEasyRests}</li>
 *   <li>{@code findEasyRestsByPath}</li>
 *   <li>{@code findEasyRestByPathAndMethod}</li>
 * </ul>
 * </p>
 */
@IntegrationTest
@Transactional
class EasyRestDaoImplIntegrationTest extends ServicelayerJUnit5BaseTest {

    private static final String IMPEX_SETUP   = "/easyrest/test/dao/easyrestdao-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easyrest/test/dao/easyrestdao-integration-test-cleanup.impex";

    private static final String TEST_PATH   = "/it/dao/test";
    private static final String UNKNOWN_PATH = "/non/existent/path/xyz";
    private static final HTTPMethods TEST_METHOD = HTTPMethods.GET;

    @Resource
    private EasyRestDao easyrestDao;

    @Resource
    private ImportService importService;

    @BeforeEach
    void setUp() {
        importService.importData(new ClasspathImpExResource(IMPEX_SETUP, "utf-8"));
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
    }

    // -----------------------------------------------------------------------
    // findAllEasyRests
    // -----------------------------------------------------------------------

    @Test
    void findAllEasyRests_shouldIncludeFixtureRecord() {
        final List<EasyRestModel> all = easyrestDao.findAllEasyRests();

        assertNotNull(all);
        assertTrue(all.stream().anyMatch(r -> TEST_PATH.equals(r.getPath())),
                "Should find at least the fixture EasyRest");
    }

    // -----------------------------------------------------------------------
    // findEasyRestsByPath – parameterized over path → expected list behavior
    // -----------------------------------------------------------------------

    static Stream<Arguments> findByPathCases() {
        return Stream.of(
                Arguments.of("existing path → non-empty list",   TEST_PATH,    true),
                Arguments.of("non-existing path → empty list",   UNKNOWN_PATH, false)
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("findByPathCases")
    void findEasyRestsByPath_returnsExpectedList(final String label,
            final String path,
            final boolean expectNonEmpty) {
        final List<EasyRestModel> results = easyrestDao.findEasyRestsByPath(path);

        assertNotNull(results, label + ": result must not be null");
        if (expectNonEmpty) {
            assertAll(label,
                    () -> assertFalse(results.isEmpty(), "List should not be empty"),
                    () -> assertTrue(results.stream().allMatch(r -> path.equals(r.getPath())),
                            "All results must match the requested path")
            );
        } else {
            assertTrue(results.isEmpty(), label + ": list should be empty");
        }
    }

    @Test
    void findEasyRestsByPath_nullPath_shouldThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> easyrestDao.findEasyRestsByPath(null));
    }

    // -----------------------------------------------------------------------
    // findEasyRestByPathAndMethod – parameterized over path+method → model/null
    // -----------------------------------------------------------------------

    static Stream<Arguments> findByPathAndMethodCases() {
        return Stream.of(
                Arguments.of("existing path + method → model returned", TEST_PATH,    TEST_METHOD,       true),
                Arguments.of("existing path + wrong method → null",      TEST_PATH,    HTTPMethods.DELETE, false),
                Arguments.of("non-existing path → null",                 UNKNOWN_PATH, TEST_METHOD,       false)
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("findByPathAndMethodCases")
    void findEasyRestByPathAndMethod_returnsExpectedResult(final String label,
            final String path,
            final HTTPMethods method,
            final boolean expectModel) {
        final EasyRestModel model = easyrestDao.findEasyRestByPathAndMethod(path, method);

        if (expectModel) {
            assertAll(label,
                    () -> assertNotNull(model, "Model should be found"),
                    () -> assertEquals(path, model.getPath(), "Path should match")
            );
        } else {
            assertNull(model, label + ": should return null");
        }
    }

    @Test
    void findEasyRestByPathAndMethod_nullPath_shouldThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> easyrestDao.findEasyRestByPathAndMethod(null, TEST_METHOD));
    }

    @Test
    void findEasyRestByPathAndMethod_nullMethod_shouldThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> easyrestDao.findEasyRestByPathAndMethod(TEST_PATH, null));
    }
}
