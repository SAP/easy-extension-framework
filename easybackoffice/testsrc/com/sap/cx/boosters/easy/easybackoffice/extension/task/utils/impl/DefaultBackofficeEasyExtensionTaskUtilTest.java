/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.extension.task.utils.impl;

import com.hybris.backoffice.constants.BackofficeConstants;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.bootstrap.config.ExtensionInfo;
import de.hybris.platform.hac.facade.HacExtensionsFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DefaultBackofficeEasyExtensionTaskUtil}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultBackofficeEasyExtensionTaskUtil Unit Tests")
class DefaultBackofficeEasyExtensionTaskUtilTest {

    @Mock
    private HacExtensionsFacade hacExtensionsFacade;

    private DefaultBackofficeEasyExtensionTaskUtil util;

    @BeforeEach
    void setUp() {
        util = new DefaultBackofficeEasyExtensionTaskUtil(hacExtensionsFacade);
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private ExtensionInfo extensionDataWithName(String name) {
        final ExtensionInfo data = mock(ExtensionInfo.class);
        when(data.getName()).thenReturn(name);
        return data;
    }

    // -----------------------------------------------------------------------
    // isBackofficeContextAvailable
    // -----------------------------------------------------------------------

    // The platform only runs a test class that has a test outside of the nested classes
    @Test
    @DisplayName("should return false when backoffice extension webroot is '<disabled>'")
    void shouldReturnFalse_whenWebrootIsDisabledSentinel() {
        // given
        final ExtensionInfo backofficeExt = extensionDataWithName(BackofficeConstants.EXTENSIONNAME);
        when(hacExtensionsFacade.getTenantSpecificExtensions()).thenReturn(List.of(backofficeExt));
        when(hacExtensionsFacade.getWebrootForExtension(backofficeExt)).thenReturn("<disabled>");

        // when
        final boolean result = util.isBackofficeContextAvailable();

        // then
        assertFalse(result, "Backoffice context should be unavailable when webroot is '<disabled>'");
    }

    @Nested
    @DisplayName("isBackofficeContextAvailable()")
    class IsBackofficeContextAvailable {

        @Test
        @DisplayName("should return false when backoffice extension webroot is '<DISABLED>' (case-insensitive)")
        void shouldReturnFalse_whenWebrootIsDisabledSentinelUpperCase() {
            // given
            final ExtensionInfo backofficeExt = extensionDataWithName(BackofficeConstants.EXTENSIONNAME);
            when(hacExtensionsFacade.getTenantSpecificExtensions()).thenReturn(List.of(backofficeExt));
            when(hacExtensionsFacade.getWebrootForExtension(backofficeExt)).thenReturn("<DISABLED>");

            // when
            final boolean result = util.isBackofficeContextAvailable();

            // then
            assertFalse(result, "Case-insensitive '<DISABLED>' should also be treated as disabled");
        }

        @Test
        @DisplayName("should return true when backoffice extension webroot is a real path")
        void shouldReturnTrue_whenWebrootIsRealPath() {
            // given
            final ExtensionInfo backofficeExt = extensionDataWithName(BackofficeConstants.EXTENSIONNAME);
            when(hacExtensionsFacade.getTenantSpecificExtensions()).thenReturn(List.of(backofficeExt));
            when(hacExtensionsFacade.getWebrootForExtension(backofficeExt)).thenReturn("/backoffice");

            // when
            final boolean result = util.isBackofficeContextAvailable();

            // then
            assertTrue(result, "Backoffice context should be available when webroot is a real path");
        }

        @Test
        @DisplayName("should return true when backoffice extension is not present in the tenant extensions list")
        void shouldReturnTrue_whenBackofficeExtensionNotInList() {
            // given - no backoffice extension registered
            final ExtensionInfo otherExt = extensionDataWithName("someotherextension");
            when(hacExtensionsFacade.getTenantSpecificExtensions()).thenReturn(List.of(otherExt));

            // when
            final boolean result = util.isBackofficeContextAvailable();

            // then
            assertTrue(result, "Backoffice context should be considered available when backoffice is not in the extension list");
        }

        @Test
        @DisplayName("should return true when tenant extension list is empty")
        void shouldReturnTrue_whenTenantExtensionListIsEmpty() {
            // given
            when(hacExtensionsFacade.getTenantSpecificExtensions()).thenReturn(Collections.emptyList());

            // when
            final boolean result = util.isBackofficeContextAvailable();

            // then
            assertTrue(result, "Backoffice context should be considered available when extension list is empty");
        }

        @ParameterizedTest(name = "[{index}] webroot=''{0}'' → available={1}")
        @MethodSource("webrootScenarios")
        @DisplayName("should correctly determine availability based on webroot value")
        void shouldDetermineAvailabilityByWebroot(String webroot, boolean expectedAvailable) {
            // given
            final ExtensionInfo backofficeExt = extensionDataWithName(BackofficeConstants.EXTENSIONNAME);
            when(hacExtensionsFacade.getTenantSpecificExtensions()).thenReturn(List.of(backofficeExt));
            when(hacExtensionsFacade.getWebrootForExtension(backofficeExt)).thenReturn(webroot);

            // when
            final boolean result = util.isBackofficeContextAvailable();

            // then
            if (expectedAvailable) {
                assertTrue(result, "Should be available for webroot: " + webroot);
            } else {
                assertFalse(result, "Should NOT be available for webroot: " + webroot);
            }
        }

        static Stream<Arguments> webrootScenarios() {
            return Stream.of(
                    Arguments.of("<disabled>",  false),
                    Arguments.of("<DISABLED>",  false),
                    Arguments.of("<Disabled>",  false),
                    Arguments.of("/backoffice", true),
                    Arguments.of("/",           true),
                    Arguments.of("backoffice",  true)
            );
        }
    }
}

