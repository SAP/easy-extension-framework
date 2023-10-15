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
import org.junit.Before;
import org.junit.Test;

import java.util.*;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.collection.IsMapContaining.hasEntry;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;


@UnitTest
public class DefaultEasyBackofficeServiceTest {

    private EasyBackofficeService easyBackofficeService;
    private FlexibleSearchService mockedFlexibleSeachService;

    @Before
    public void setUp() {
        mockedFlexibleSeachService = mock(FlexibleSearchService.class);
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
        defaultEasyBackofficeService.setFlexibleSearchService(mockedFlexibleSeachService);
        defaultEasyBackofficeService.setUserService(mockedUserService);
        easyBackofficeService = defaultEasyBackofficeService;
    }

    @Test
    public void testConfigurationRead() {
        // given
        final List<EasyBackofficeConfigurationModel> testConfigurations = getTestConfigurations();
        when(mockedFlexibleSeachService.<EasyBackofficeConfigurationModel>search(anyString(), anyMap()))
                .thenReturn(new SearchResultImpl<>(testConfigurations, 1, 0, 0));

        // when
        final Map<String, Object> configuration = easyBackofficeService.getConfiguration();

        // then
        assertThat(configuration, hasEntry("section1", "value1"));
        assertThat(configuration, hasEntry("section2", Arrays.asList(1, 2, 3)));
        assertThat(configuration, hasEntry("section3", Map.of("childsection1", "value2", "childsection2", "value3")));
    }

    private static List<EasyBackofficeConfigurationModel> getTestConfigurations() {
        final EasyBackofficeConfigurationModel sampleConfiguration = new EasyBackofficeConfigurationModel();
        sampleConfiguration.setName("Default");
        sampleConfiguration.setPriority(0);
        sampleConfiguration.setConfiguration(
                "{\"section1\": \"value1\", \"section2\": [1, 2, 3], \"section3\": {\"childsection1\": \"value2\", \"childsection2\": \"value3\"}}");
        final List<EasyBackofficeConfigurationModel> testConfigurations = new ArrayList<>();
        testConfigurations.add(sampleConfiguration);
        return testConfigurations;
    }

    @Test
    public void testConfigurationMerge() {
        // given
        final List<EasyBackofficeConfigurationModel> testConfigurations = getTestConfigurationsForMerge();
        when(mockedFlexibleSeachService.<EasyBackofficeConfigurationModel>search(anyString(), anyMap()))
                .thenReturn(new SearchResultImpl<>(testConfigurations, 2, 0, 0));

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

    private static List<EasyBackofficeConfigurationModel> getTestConfigurationsForMerge() {
        final List<EasyBackofficeConfigurationModel> testConfigurations = new ArrayList<>();
        EasyBackofficeConfigurationModel sampleConfiguration = new EasyBackofficeConfigurationModel();
        sampleConfiguration.setName("Default");
        sampleConfiguration.setPriority(0);
        sampleConfiguration.setConfiguration(
                "{\"section1\": \"value1\", \"section2\": [1, 2, 3], \"section3\": {\"childsection1\": \"value2\", \"childsection2\": \"value3\"}}");
        testConfigurations.add(sampleConfiguration);

        sampleConfiguration = new EasyBackofficeConfigurationModel();
        sampleConfiguration.setName("Test");
        sampleConfiguration.setPriority(10);
        sampleConfiguration
                .setConfiguration(
                        "{\"section1\": \"updatedvalue1\", \"section2\": [1, 2, 3, 4], \"section3\": {\"childsection1\": null}}");
        testConfigurations.add(sampleConfiguration);
        return testConfigurations;
    }
}
