/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.security;

import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
class EasySecretsTest {

    @ParameterizedTest
    @CsvSource({
            "https://host/repo.git, https://host/repo.git",
            "https://name:word@host/repo.git, https://host/repo.git",
            "https://token@host/repo.git?key=value is wrong, https://host/repo.git is wrong",
            "Is this right? Yes, Is this right? Yes",
            "me@example.com, me@example.com"
    })
    void hideInUrls_removesOnlyLoginsAndParametersOfAddresses(final String text, final String expected) {
        assertEquals(expected, EasySecrets.hideInUrls(text));
    }

    @Test
    void hide_repository_removesLoginAndSecret() {
        final EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        when(repository.getLogin()).thenReturn("git");
        when(repository.getSecret()).thenReturn("s3cr3t$1");

        // The login is also a part of another word, which stays
        assertEquals("*** has no access with *** to github", EasySecrets.hide("git has no access with s3cr3t$1 to github", repository));
    }

    @Test
    void hide_repositoryWithoutLogin_changesNothingElse() {
        assertEquals("a text", EasySecrets.hide("a text", mock(EasyGitRepositoryModel.class)));
        assertEquals("a text", EasySecrets.hide("a text", mock(EasyRepositoryModel.class)));
        assertNull(EasySecrets.hide(null, mock(EasyGitRepositoryModel.class)));
    }

    @Test
    void hide_values_removesTheLongestFirst() {
        assertEquals("key *** and ***, 1", EasySecrets.hide("key abcdef and abcd, 1", Arrays.asList("abcd", null, "abcdef", "1")));
        assertNull(EasySecrets.hide(null, List.of("abcd")));
    }
}
