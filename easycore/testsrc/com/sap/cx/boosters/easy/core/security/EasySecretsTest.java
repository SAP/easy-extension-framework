/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.security;

import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
class EasySecretsTest {

    @Test
    void hide_repository_removesLoginAndSecret() {
        final EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        when(repository.getLogin()).thenReturn("git");
        when(repository.getSecret()).thenReturn("s3cr3t$1");

        // The login is also a part of another word, which stays
        assertEquals("*** has no access with *** to github", EasySecrets.hide("git has no access with s3cr3t$1 to github", repository));
    }

    @Test
    void hide_repository_removesTheLoginOfAnAddress() {
        assertEquals("No access to https://example.com/shop.git", EasySecrets.hide("No access to https://name:word@example.com/shop.git", mock(EasyRepositoryModel.class)));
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
