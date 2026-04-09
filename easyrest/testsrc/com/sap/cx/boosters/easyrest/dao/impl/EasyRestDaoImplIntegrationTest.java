/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.dao.impl;

import com.sap.cx.boosters.easyrest.dao.EasyRestDao;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.List;

import static org.junit.Assert.*;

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
public class EasyRestDaoImplIntegrationTest extends ServicelayerTransactionalTest {

    private static final String IMPEX_SETUP   = "/easyrest/test/dao/easyrestdao-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easyrest/test/dao/easyrestdao-integration-test-cleanup.impex";

    private static final String TEST_PATH   = "/it/dao/test";
    private static final HTTPMethods TEST_METHOD = HTTPMethods.GET;

    @Resource
    private EasyRestDao easyrestDao;

    @Before
    public void setUp() throws Exception {
        importCsv(IMPEX_SETUP, "utf-8");
    }

    @After
    public void tearDown() throws Exception {
        importCsv(IMPEX_CLEANUP, "utf-8");
    }

    // -----------------------------------------------------------------------
    // findAllEasyRests
    // -----------------------------------------------------------------------

    @Test
    public void findAllEasyRests_shouldIncludeFixtureRecord() {
        List<EasyRestModel> all = easyrestDao.findAllEasyRests();

        assertNotNull(all);
        assertTrue("Should find at least the fixture EasyRest",
                all.stream().anyMatch(r -> TEST_PATH.equals(r.getPath())));
    }

    // -----------------------------------------------------------------------
    // findEasyRestsByPath
    // -----------------------------------------------------------------------

    @Test
    public void findEasyRestsByPath_existingPath_shouldReturnNonEmptyList() {
        List<EasyRestModel> results = easyrestDao.findEasyRestsByPath(TEST_PATH);

        assertNotNull(results);
        assertFalse("Should find the fixture EasyRest by path", results.isEmpty());
        assertTrue(results.stream().allMatch(r -> TEST_PATH.equals(r.getPath())));
    }

    @Test
    public void findEasyRestsByPath_nonExistingPath_shouldReturnEmptyList() {
        List<EasyRestModel> results = easyrestDao.findEasyRestsByPath("/non/existent/path/xyz");

        assertNotNull(results);
        assertTrue("Non-existent path must return empty list", results.isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void findEasyRestsByPath_nullPath_shouldThrow() {
        easyrestDao.findEasyRestsByPath(null);
    }

    // -----------------------------------------------------------------------
    // findEasyRestByPathAndMethod
    // -----------------------------------------------------------------------

    @Test
    public void findEasyRestByPathAndMethod_existingPathAndMethod_shouldReturnModel() {
        EasyRestModel model = easyrestDao.findEasyRestByPathAndMethod(TEST_PATH, TEST_METHOD);

        assertNotNull("Should find fixture by path + method", model);
        assertEquals(TEST_PATH,   model.getPath());
    }

    @Test
    public void findEasyRestByPathAndMethod_wrongMethod_shouldReturnNull() {
        EasyRestModel model = easyrestDao.findEasyRestByPathAndMethod(TEST_PATH, HTTPMethods.DELETE);

        assertNull("Wrong method must return null", model);
    }

    @Test
    public void findEasyRestByPathAndMethod_nonExistingPath_shouldReturnNull() {
        EasyRestModel model = easyrestDao.findEasyRestByPathAndMethod("/no/such/path", TEST_METHOD);

        assertNull("Non-existent path must return null", model);
    }

    @Test(expected = IllegalArgumentException.class)
    public void findEasyRestByPathAndMethod_nullPath_shouldThrow() {
        easyrestDao.findEasyRestByPathAndMethod(null, TEST_METHOD);
    }

    @Test(expected = IllegalArgumentException.class)
    public void findEasyRestByPathAndMethod_nullMethod_shouldThrow() {
        easyrestDao.findEasyRestByPathAndMethod(TEST_PATH, null);
    }
}

