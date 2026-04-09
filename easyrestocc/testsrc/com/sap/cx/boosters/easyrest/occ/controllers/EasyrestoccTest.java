/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.controllers;

import com.sap.cx.boosters.easyrest.occ.constants.EasyrestoccConstants;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.testframework.HybrisJUnit4TransactionalTest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;


/**
 * Unit Tests for the Easyrestocc extension.
 */
@UnitTest
public class EasyrestoccTest extends HybrisJUnit4TransactionalTest {

    @Before
    public void setUp() {
        // implement here code executed before each test
    }

    @After
    public void tearDown() {
        // implement here code executed after each test
    }

    @Test
    public void constants_extensionName_isCorrect() {
        assertEquals("easyrestocc", EasyrestoccConstants.EXTENSIONNAME);
    }

    @Test
    public void constants_easyRestOccRequestMapping_isCorrect() {
        assertNotNull(EasyrestoccConstants.EASY_REST_OCC_REQUEST_MAPPING);
        assertEquals("**/easy/**", EasyrestoccConstants.EASY_REST_OCC_REQUEST_MAPPING);
    }
}

