/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.controllers;

import de.hybris.platform.testframework.HybrisJUnit4TransactionalTest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertTrue;


/**
 * JUnit Tests for the Easyrestocc extension
 */
public class EasyrestoccTest extends HybrisJUnit4TransactionalTest {
    @Before
    public void setUp() {
        // implement here code executed before each test
    }

    @After
    public void tearDown() {
        // implement here code executed after each test
    }

    /**
     * This is a sample test method.
     */
    @Test
    public void testEasyrestocc() {
        final boolean testTrue = true;
        assertTrue("true is not true", testTrue);
    }
}

