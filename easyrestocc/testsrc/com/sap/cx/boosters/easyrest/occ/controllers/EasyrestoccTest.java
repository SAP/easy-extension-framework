/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.controllers;

import com.sap.cx.boosters.easyrest.occ.constants.EasyrestoccConstants;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Unit Tests for the Easyrestocc extension.
 */
@UnitTest
@DisplayName("EasyrestoccTest Integration Tests")
class EasyrestoccTest {

    @BeforeEach
    void setUp() {
        // implement here code executed before each test
    }

    @AfterEach
    void tearDown() {
        // implement here code executed after each test
    }

    @Test
    void constants_extensionName_isCorrect() {
        assertEquals("easyrestocc", EasyrestoccConstants.EXTENSIONNAME);
    }

    @Test
    void constants_easyRestOccRequestMapping_isCorrect() {
        assertNotNull(EasyrestoccConstants.EASY_REST_OCC_REQUEST_MAPPING);
        assertEquals("**/easy/**", EasyrestoccConstants.EASY_REST_OCC_REQUEST_MAPPING);
    }
}

