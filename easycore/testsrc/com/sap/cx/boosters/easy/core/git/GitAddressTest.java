/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.git;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.git.impl.DefaultEasyGitService;
import de.hybris.bootstrap.annotations.UnitTest;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@UnitTest
class GitAddressTest {

    @ParameterizedTest
    @CsvSource({
            "https://example.com/shop.git, https://example.com/shop.git",
            "https://name:word@example.com/shop.git, https://example.com/shop.git",
            "https://name@example.com/shop.git: 500 Server Error, https://example.com/shop.git: 500 Server Error",
            "https://example.com/shop.git?key=word, https://example.com/shop.git",
            "https://word@example.com/shop.git?key=word is wrong, https://example.com/shop.git is wrong",
            "Is this right? Yes, Is this right? Yes",
            "git@example.com:shop.git, git@example.com:shop.git"
    })
    void withoutLogin_keepsTheRestOfTheText(final String text, final String expected) {
        assertEquals(expected, GitAddress.withoutLogin(text));
    }

    @Test
    void withoutLogin_textIsMissing() {
        assertNull(GitAddress.withoutLogin((String) null));
    }

    @Test
    void withoutLogin_errorKeepsItsCausesAndTheirPlaces() {
        final IOException cause = new IOException("http://name:word@localhost/shop.git: refused");
        final Exception error = new Exception("http://name:word@localhost/shop.git: failed", cause);

        final EasyCoreException copy = GitAddress.withoutLogin(error);

        assertEquals("http://localhost/shop.git: failed", copy.getMessage());
        assertEquals("java.io.IOException: http://localhost/shop.git: refused", copy.getCause().getMessage());
        assertArrayEquals(cause.getStackTrace(), copy.getCause().getStackTrace());
    }

    /**
     * Nothing listens on port 1, and Git names the address in its error.
     */
    @Test
    void listRemoteTags_errorHasTheAddressWithoutTheLogin() {
        final DefaultEasyGitService service = new DefaultEasyGitService();

        final EasyCoreException failure = assertThrows(EasyCoreException.class,
                () -> service.listRemoteTags("http://name:word@localhost:1/shop.git", null, null));

        final String text = ExceptionUtils.getStackTrace(failure);
        assertTrue(text.contains("http://localhost:1/shop.git"), text);
        assertFalse(text.contains("word"), text);
    }
}
