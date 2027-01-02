/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.security;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.populator.EasyGitRepositoryModelToDomainPopulator;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
class EasyConsoleDataTest {

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @CsvSource({
            "ROLE_ADMINGROUP, true",
            "ROLE_HAC_CONSOLE_EASY_ADMIN, true",
            "ROLE_HAC_CONSOLE_EASY_MANAGER, true",
            "ROLE_HAC_CONSOLE_EASY_VIEWER, false"
    })
    void forCurrentUser_onlyInstallersGetLoginAndConfiguration(final String role, final boolean expected) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("user", "", role));

        check(expected);
    }

    @Test
    void forCurrentUser_secretSettingsAreOnlyNamed() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("user", "", "ROLE_ADMINGROUP"));
        final EasyExtension extension = new EasyExtension();
        extension.setConfiguration(Map.of("size", 7, "apiKey", "value"));
        final EasyRepository repository = new EasyRepository();
        repository.setExtensions(List.of(extension));

        EasyConsoleData.forCurrentUser(List.of(repository));

        assertEquals(Map.of("size", 7), extension.getConfiguration());
        assertEquals(List.of("apiKey"), extension.getHiddenSettings());
    }

    @Test
    void forCurrentUser_nobodyIsSignedIn() {
        check(false);
    }

    private static void check(final boolean expected) {
        final Map<String, Object> configuration = Map.of("color", "value");
        final EasyExtension extension = new EasyExtension();
        extension.setConfiguration(configuration);
        final EasyExtension single = new EasyExtension();
        single.setConfiguration(configuration);
        final EasyRepository repository = new EasyRepository();
        repository.setCode("shop");
        repository.setLogin("login");
        repository.setExtensions(List.of(extension));

        EasyConsoleData.forCurrentUser(List.of(repository));
        EasyConsoleData.forCurrentUser(single);

        assertEquals("shop", repository.getCode());
        assertEquals(!expected, repository.isReadOnly());
        assertEquals(expected ? "login" : null, repository.getLogin());
        assertEquals(expected ? configuration : null, extension.getConfiguration());
        assertEquals(expected ? configuration : null, single.getConfiguration());
    }

    @Test
    void addressOfARepositoryHasNoLogin() {
        final EasyGitRepositoryModel model = mock(EasyGitRepositoryModel.class);
        when(model.getUrl()).thenReturn("https://name:word@example.com/shop.git");
        final EasyRepository repository = new EasyRepository();

        new EasyGitRepositoryModelToDomainPopulator().populate(model, repository);

        assertEquals("https://example.com/shop.git", repository.getUrl());
        assertNull(repository.getLogin());
    }
}
