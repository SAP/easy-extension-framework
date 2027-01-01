/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.git.EasyGitService;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import jakarta.validation.ValidationException;
import org.apache.commons.configuration2.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    @Mock
    private EasyGitService easyGitService;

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
    // getLatestFromRepository
    // -------------------------------------------------------------------------

    @ParameterizedTest
    @CsvSource({"INVALID_URL, is not a Git repository", "BRANCH_NOT_FOUND, branch 'main' does not exist", "NOT_AUTHORIZED, Check the login and the secret",
            "AUTHENTICATION_REQUIRED, Check the login and the secret", "ERROR, status ERROR"})
    void failedUpdateSaysWhatIsWrong(final GIT_STATUS status, final String reason) throws EasyCoreException {
        final EasyGitRepositoryModel repository = buildRepository();
        given(easyGitService.pullRepo(repository)).willReturn(status);

        final String message = assertThrows(EasyCoreException.class, () -> provider.getLatestFromRepository(repository)).getMessage();

        assertTrue(message.contains(REPO_CODE) && message.contains(reason), message);
    }

    @ParameterizedTest
    @CsvSource(value = {"v2, release 'v2'", "NONE, branch 'main'"}, nullValues = "NONE")
    void failedUpdateOfASystemRepositoryNamesReleaseOrBranch(final String release, final String version) throws EasyCoreException {
        final EasySystemGitRepositoryModel repository = mock(EasySystemGitRepositoryModel.class);
        given(repository.getCode()).willReturn(REPO_CODE);
        given(repository.getBranch()).willReturn("main");
        given(repository.getRelease()).willReturn(release);
        given(easyGitService.pullRelease(null, release, null, null, null)).willReturn(GIT_STATUS.BRANCH_NOT_FOUND);
        given(easyGitService.pullRepo(repository)).willReturn(GIT_STATUS.BRANCH_NOT_FOUND);
        final EasySystemGitRepositoryProvider systemProvider = new EasySystemGitRepositoryProvider();
        systemProvider.setEasyGitService(easyGitService);

        final String message = assertThrows(EasyCoreException.class, () -> systemProvider.getLatestFromRepository(repository)).getMessage();

        assertEquals(String.format("Cannot update system repository '%s': %s does not exist in Git.", REPO_CODE, version), message);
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

