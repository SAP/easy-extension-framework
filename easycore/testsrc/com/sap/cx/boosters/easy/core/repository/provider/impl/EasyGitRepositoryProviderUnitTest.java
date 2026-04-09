/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import jakarta.validation.ValidationException;
import org.apache.commons.configuration2.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import java.lang.reflect.Field;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

/**
 * Unit tests for hash validation logic in {@link EasyGitRepositoryProvider}.
 * These tests exercise {@link EasyGitRepositoryProvider#validateRepositoryHash} in isolation,
 * without a running SAP Commerce platform, by directly controlling the
 * {@code CONFIGURED_REPOSITORY_HASHES} state via the
 * {@link EasyGitRepositoryProvider#afterPropertiesSet()} lifecycle method with a mocked
 * {@link ConfigurationService}.
 */
@UnitTest
public class EasyGitRepositoryProviderUnitTest {

    private static final String REPO_CODE = "unit-test-repository";
    private static final String HASH_KEY = String.format(
            EasyGitRepositoryProvider.REPOSITORY_HASH_PROPERTY_KEY_PATTERN, REPO_CODE);
    private static final String KNOWN_HASH = "AABBCCDDEEFF00112233";

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private EasyCoreHelper easyCoreHelper;

    @InjectMocks
    private EasyGitRepositoryProvider provider;

    @Before
    public void setUp() throws Exception {
        try (var mocks = MockitoAnnotations.openMocks(this)) {
            // intentionally empty — openMocks registers the mocks; closed after setup
        }

        // Reset the static map so each test starts from an uninitialised state.
        Field hashesField = EasyGitRepositoryProvider.class.getDeclaredField("CONFIGURED_REPOSITORY_HASHES");
        hashesField.setAccessible(true);
        ((Map<?, ?>) hashesField.get(null)).clear();

        // Prime with the known hash via the normal startup path
        Configuration config = mock(Configuration.class);
        given(configurationService.getConfiguration()).willReturn(config);
        Iterator<String> keys = List.of(HASH_KEY).iterator();
        given(config.getKeys(EasyGitRepositoryProvider.REPOSITORY_HASH_PROPERTY_KEY_PREFIX)).willReturn(keys);
        given(config.getString(HASH_KEY)).willReturn(KNOWN_HASH);
        provider.afterPropertiesSet();
    }

    private EasyGitRepositoryModel buildRepository() {
        EasyGitRepositoryModel repo = mock(EasyGitRepositoryModel.class);
        given(repo.getCode()).willReturn(REPO_CODE);
        given(repo.getName()).willReturn("Unit Test Repository");
        given(repo.getUrl()).willReturn("https://github.com/example/repo");
        given(repo.getBranch()).willReturn("main");
        given(repo.getLogin()).willReturn(null);
        given(repo.getSecret()).willReturn(null);
        given(repo.getValidated()).willReturn(Boolean.TRUE);
        given(repo.getCreationtime()).willReturn(new Date(0));
        return repo;
    }

    @Test
    public void validateRepositoryHash_hashCheckDisabled_passes() {
        given(easyCoreHelper.isEasyRepositoryCheckHashEnabled()).willReturn(false);
        // Should not throw regardless of stored hashes
        provider.validateRepositoryHash(buildRepository());
    }

    @Test
    public void validateRepositoryHash_matchingHash_passes() {
        given(easyCoreHelper.isEasyRepositoryCheckHashEnabled()).willReturn(true);
        given(easyCoreHelper.getHashForContent(org.mockito.ArgumentMatchers.anyString())).willReturn(KNOWN_HASH);

        provider.validateRepositoryHash(buildRepository());
    }

    @Test
    public void validateRepositoryHash_mismatchedHash_throwsValidationException() {
        given(easyCoreHelper.isEasyRepositoryCheckHashEnabled()).willReturn(true);
        given(easyCoreHelper.getHashForContent(org.mockito.ArgumentMatchers.anyString())).willReturn("DIFFERENT_HASH");

        assertThrows(ValidationException.class, () -> provider.validateRepositoryHash(buildRepository()));
    }
}

