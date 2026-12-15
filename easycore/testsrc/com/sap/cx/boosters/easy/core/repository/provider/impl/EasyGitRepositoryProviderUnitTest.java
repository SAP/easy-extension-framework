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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
class EasyGitRepositoryProviderUnitTest {

    private static final String REPO_CODE  = "unit-test-repository";
    private static final String HASH_KEY   = String.format(
            EasyGitRepositoryProvider.REPOSITORY_HASH_PROPERTY_KEY_PATTERN, REPO_CODE);
    private static final String KNOWN_HASH = "AABBCCDDEEFF00112233";

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private EasyCoreHelper easyCoreHelper;

    @InjectMocks
    private EasyGitRepositoryProvider provider;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this).close();

        // Reset the static map so each test starts from an uninitialised state
        final Field hashesField = EasyGitRepositoryProvider.class.getDeclaredField("CONFIGURED_REPOSITORY_HASHES");
        hashesField.setAccessible(true);
        ((Map<?, ?>) hashesField.get(null)).clear();

        // Prime with the known hash via the normal startup path
        final Configuration config = mock(Configuration.class);
        given(configurationService.getConfiguration()).willReturn(config);
        final Iterator<String> keys = List.of(HASH_KEY).iterator();
        given(config.getKeys(EasyGitRepositoryProvider.REPOSITORY_HASH_PROPERTY_KEY_PREFIX)).willReturn(keys);
        given(config.getString(HASH_KEY)).willReturn(KNOWN_HASH);
        provider.afterPropertiesSet();
    }

    // -------------------------------------------------------------------------
    // validateRepositoryHash — parameterized over check-enabled / hash / expected outcome
    // -------------------------------------------------------------------------

    static Stream<Arguments> validateRepositoryHashParameters() {
        return Stream.of(
                Arguments.of("hash check disabled → passes regardless of hash",
                        false, null,            false),
                Arguments.of("hash check enabled, matching hash → passes",
                        true,  KNOWN_HASH,       false),
                Arguments.of("hash check enabled, mismatched hash → throws ValidationException",
                        true,  "DIFFERENT_HASH", true)
        );
    }

    @ParameterizedTest(name = "validateRepositoryHash [{index}] {0}")
    @MethodSource("validateRepositoryHashParameters")
    void validateRepositoryHash(final String description,
                                       final boolean hashCheckEnabled,
                                       final String computedHash,
                                       final boolean expectException) {
        given(easyCoreHelper.isEasyRepositoryCheckHashEnabled()).willReturn(hashCheckEnabled);
        if (computedHash != null) {
            given(easyCoreHelper.getHashForContent(ArgumentMatchers.anyString())).willReturn(computedHash);
        }

        final EasyGitRepositoryModel repo = buildRepository();

        if (expectException) {
            assertThrows(ValidationException.class,
                    () -> provider.validateRepositoryHash(repo),
                    "validateRepositoryHash must throw ValidationException for: " + description);
        } else {
            assertDoesNotThrow(
                    () -> provider.validateRepositoryHash(repo),
                    "validateRepositoryHash must not throw for: " + description);
        }
    }

    // -------------------------------------------------------------------------
    // Helper
    // -------------------------------------------------------------------------

    private EasyGitRepositoryModel buildRepository() {
        final EasyGitRepositoryModel repo = mock(EasyGitRepositoryModel.class);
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
}

