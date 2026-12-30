/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.service.impl;

import com.sap.cx.boosters.easy.easybackoffice.model.EasyBackofficeConfigurationModel;
import com.sap.cx.boosters.easy.easybackoffice.service.EasyBackofficeService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.security.PrincipalGroupModel;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.search.impl.SearchResultImpl;
import de.hybris.platform.servicelayer.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.*;
import java.util.stream.Stream;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.collection.IsMapContaining.hasEntry;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;


@UnitTest
@DisplayName("DefaultEasyBackofficeService Unit Tests")
class DefaultEasyBackofficeServiceTest {

    private EasyBackofficeService easyBackofficeService;
    private FlexibleSearchService mockedFlexibleSearchService;

    @BeforeEach
    void setUp() {
        mockedFlexibleSearchService = mock(FlexibleSearchService.class);
        UserService mockedUserService = mock(UserService.class);
        final PrincipalGroupModel adminGroup = new PrincipalGroupModel();
        adminGroup.setUid("admingroup");
        final Set<PrincipalGroupModel> groups = new HashSet<>();
        groups.add(adminGroup);
        final UserModel mockedAdmin = mock(UserModel.class);
        when(mockedAdmin.getUid()).thenReturn("admin");
        when(mockedAdmin.getAllGroups()).thenReturn(groups);
        when(mockedUserService.getCurrentUser()).thenReturn(mockedAdmin);

        final DefaultEasyBackofficeService defaultEasyBackofficeService = new DefaultEasyBackofficeService();
        defaultEasyBackofficeService.setFlexibleSearchService(mockedFlexibleSearchService);
        defaultEasyBackofficeService.setUserService(mockedUserService);
        easyBackofficeService = defaultEasyBackofficeService;
    }

    // -----------------------------------------------------------------------
    // Helper: stub the search to return a given list
    // -----------------------------------------------------------------------

    private void stubSearch(List<EasyBackofficeConfigurationModel> configs) {
        when(mockedFlexibleSearchService.<EasyBackofficeConfigurationModel>search(anyString(), anyMap()))
                .thenReturn(new SearchResultImpl<>(configs, configs.size(), 0, 0));
    }

    // -----------------------------------------------------------------------
    // Helper: build a configuration model
    // -----------------------------------------------------------------------

    private static EasyBackofficeConfigurationModel buildConfig(String name, int priority, String json) {
        final EasyBackofficeConfigurationModel model = new EasyBackofficeConfigurationModel();
        model.setName(name);
        model.setPriority(priority);
        model.setConfiguration(json);
        return model;
    }

    // -----------------------------------------------------------------------
    // Basic read
    // -----------------------------------------------------------------------

    // The platform only runs a test class that has a test outside of the nested classes
    @Test
    @DisplayName("should parse string, list, and nested-map values")
    void testConfigurationRead() {
        // given
        stubSearch(List.of(
                buildConfig("Default", 0,
                        "{\"section1\": \"value1\", \"section2\": [1, 2, 3]," +
                        " \"section3\": {\"childsection1\": \"value2\", \"childsection2\": \"value3\"}}")));

        // when
        final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

        // then
        assertThat(configuration, hasEntry("section1", "value1"));
        assertThat(configuration, hasEntry("section2", Arrays.asList(1, 2, 3)));
        assertThat(configuration, hasEntry("section3", Map.of("childsection1", "value2", "childsection2", "value3")));
    }

    @Nested
    @DisplayName("Single configuration")
    class SingleConfiguration {

        @Test
        @DisplayName("should return non-null empty map when no configurations exist")
        void testConfigurationReadEmpty() {
            // given
            stubSearch(Collections.emptyList());

            // when
            final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

            // then
            assertNotNull(configuration);
            assertTrue(configuration.isEmpty());
        }

        @ParameterizedTest(name = "[{index}] key={0}, expected={1}")
        @MethodSource("singleConfigKeyProvider")
        @DisplayName("should contain expected key-value pairs from a single configuration")
        void testSingleConfigKeys(String key, Object expectedValue) {
            stubSearch(List.of(
                    buildConfig("Default", 0,
                            "{\"strKey\": \"strVal\", \"numKey\": 42, \"boolKey\": true}")));

            final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

            assertEquals(expectedValue, configuration.get(key),
                    () -> "Unexpected value for key '" + key + "'");
        }

        static Stream<Arguments> singleConfigKeyProvider() {
            return Stream.of(
                    Arguments.of("strKey", "strVal"),
                    Arguments.of("numKey", 42),
                    Arguments.of("boolKey", true)
            );
        }
    }

    // -----------------------------------------------------------------------
    // Priority-based merging
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Priority merging")
    class PriorityMerging {

        @Test
        @DisplayName("high-priority config should override scalar and list values from low-priority")
        void testConfigurationMerge() {
            // given
            final List<EasyBackofficeConfigurationModel> configs = List.of(
                    buildConfig("Default", 0,
                            "{\"section1\": \"value1\", \"section2\": [1, 2, 3]," +
                            " \"section3\": {\"childsection1\": \"value2\", \"childsection2\": \"value3\"}}"),
                    buildConfig("Test", 10,
                            "{\"section1\": \"updatedvalue1\", \"section2\": [1, 2, 3, 4]," +
                            " \"section3\": {\"childsection1\": null}}")
            );
            stubSearch(configs);

            // when
            final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

            // then
            assertThat(configuration, hasEntry("section1", "updatedvalue1"));
            assertThat(configuration, hasEntry("section2", Arrays.asList(1, 2, 3, 4)));
            final Map<String, Object> expectedMap = new HashMap<>();
            expectedMap.put("childsection1", null);
            expectedMap.put("childsection2", "value3");
            assertThat(configuration, hasEntry("section3", expectedMap));
        }

        @Test
        @DisplayName("recursive nested-map merge should preserve low-priority keys not present in high-priority")
        void testConfigurationMergeNestedMapsArePropagated() {
            // given
            final List<EasyBackofficeConfigurationModel> configs = List.of(
                    buildConfig("Low", 0,
                            "{\"nested\": {\"keyA\": \"originalA\", \"keyB\": \"originalB\"}}"),
                    buildConfig("High", 10,
                            "{\"nested\": {\"keyA\": \"updatedA\"}}")
            );
            stubSearch(configs);

            // when
            final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

            // then
            @SuppressWarnings("unchecked")
            final Map<String, Object> nestedMap = (Map<String, Object>) configuration.get("nested");
            assertNotNull(nestedMap, "nested map should exist");
            assertEquals("updatedA", nestedMap.get("keyA"),
                    "High-priority value should override low-priority");
            assertEquals("originalB", nestedMap.get("keyB"),
                    "Low-priority key not in high-priority should be preserved");
        }

        @ParameterizedTest(name = "[{index}] key={0}, expected={1}")
        @MethodSource("mergeScenarioProvider")
        @DisplayName("merged result should contain expected key-value pair")
        void testMergeScenarios(String key, Object expected) {
            // Two configs: priority 0 is low, priority 10 is high
            final List<EasyBackofficeConfigurationModel> configs = List.of(
                    buildConfig("Low", 0,
                            "{\"sharedKey\": \"lowValue\", \"lowOnlyKey\": \"keepMe\"}"),
                    buildConfig("High", 10,
                            "{\"sharedKey\": \"highValue\", \"highOnlyKey\": \"newEntry\"}")
            );
            stubSearch(configs);

            final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

            assertEquals(expected, configuration.get(key),
                    () -> "Unexpected value for key '" + key + "'");
        }

        static Stream<Arguments> mergeScenarioProvider() {
            return Stream.of(
                    Arguments.of("sharedKey",  "highValue"),   // high-priority wins
                    Arguments.of("lowOnlyKey", "keepMe"),      // not overridden by high-priority
                    Arguments.of("highOnlyKey", "newEntry")    // new key introduced by high-priority
            );
        }

        @Test
        @DisplayName("high-priority null value should explicitly override low-priority non-null value")
        void testHighPriorityNullOverridesLowPriorityValue() {
            final List<EasyBackofficeConfigurationModel> configs = List.of(
                    buildConfig("Low", 0,  "{\"key\": \"existingValue\"}"),
                    buildConfig("High", 10, "{\"key\": null}")
            );
            stubSearch(configs);

            final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

            assertTrue(configuration.containsKey("key"), "key must be present even with null value");
            assertNull(configuration.get("key"), "High-priority null should override low-priority value");
        }

        @Test
        @DisplayName("three-level merge should apply priority ordering correctly")
        void testThreeLevelMerge() {
            final List<EasyBackofficeConfigurationModel> configs = List.of(
                    buildConfig("Low",    0,  "{\"k\": \"low\"}"),
                    buildConfig("Mid",    5,  "{\"k\": \"mid\"}"),
                    buildConfig("High",  10,  "{\"k\": \"high\"}")
            );
            stubSearch(configs);

            final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

            assertEquals("high", configuration.get("k"),
                    "Highest-priority value must win in three-level merge");
        }
    }

    // -----------------------------------------------------------------------
    // Edge cases
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Edge cases")
    class EdgeCases {

        @Test
        @DisplayName("single config with only a nested map should be returned intact")
        void testSingleNestedMapConfig() {
            stubSearch(List.of(
                    buildConfig("Nested", 0,
                            "{\"outer\": {\"inner\": \"value\"}}")));

            final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

            @SuppressWarnings("unchecked")
            final Map<String, Object> outer = (Map<String, Object>) configuration.get("outer");
            assertNotNull(outer);
            assertEquals("value", outer.get("inner"));
        }

        @Test
        @DisplayName("config with empty JSON object should yield empty map")
        void testEmptyJsonObjectConfig() {
            stubSearch(List.of(buildConfig("Empty", 0, "{}")));

            final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

            assertNotNull(configuration);
            assertTrue(configuration.isEmpty());
        }

        @Test
        @DisplayName("merging two configs where high-priority is an empty JSON object should return low-priority content")
        void testMergeWithEmptyHighPriority() {
            final List<EasyBackofficeConfigurationModel> configs = List.of(
                    buildConfig("Low",  0, "{\"k\": \"v\"}"),
                    buildConfig("High", 10, "{}")
            );
            stubSearch(configs);

            final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

            assertEquals("v", configuration.get("k"),
                    "Low-priority value must survive when high-priority config is empty");
        }

        @Test
        @DisplayName("deeply nested three-level map merge should preserve all non-overridden keys")
        void testDeeplyNestedMerge() {
            final List<EasyBackofficeConfigurationModel> configs = List.of(
                    buildConfig("Low", 0,
                            "{\"l1\": {\"l2\": {\"a\": \"origA\", \"b\": \"origB\"}}}"),
                    buildConfig("High", 10,
                            "{\"l1\": {\"l2\": {\"a\": \"newA\"}}}")
            );
            stubSearch(configs);

            final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

            @SuppressWarnings("unchecked")
            final Map<String, Object> l2 =
                    (Map<String, Object>) ((Map<String, Object>) configuration.get("l1")).get("l2");
            assertEquals("newA",  l2.get("a"), "a should be overridden");
            assertEquals("origB", l2.get("b"), "b should be preserved");
        }
    }
}
