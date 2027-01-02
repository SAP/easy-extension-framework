/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.git;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;

import java.util.regex.Pattern;

/**
 * Texts with the address of a repository, for people to read. An address can contain a login or a token.
 */
public final class GitAddress {

    private static final Pattern LOGIN = Pattern.compile("(?<=://)\\S*@");

    private static final Pattern PARAMETERS = Pattern.compile("(://[^\\s?]*)\\?\\S*");

    private GitAddress() {
        // Only static methods
    }

    /**
     * Leaves out the login and the parameters of all addresses in a text.
     *
     * @param text an address, or a message with addresses. Can be {@code null}
     * @return the text without them
     */
    public static String withoutLogin(final String text) {
        return text == null ? null : PARAMETERS.matcher(LOGIN.matcher(text).replaceAll("")).replaceAll("$1");
    }

    /**
     * Copies an error of Git, which names the address in its messages and in those of its causes.
     *
     * @param error the error
     * @return an error with the same stack traces and causes, and messages without a login
     */
    public static EasyCoreException withoutLogin(final Throwable error) {
        final EasyCoreException copy = new EasyCoreException(withoutLogin(error.getMessage()), copyCause(error.getCause()));
        copy.setStackTrace(error.getStackTrace());
        return copy;
    }

    private static Throwable copyCause(final Throwable cause) {
        if (cause == null) {
            return null;
        }
        final Exception copy = new Exception(withoutLogin(cause.toString()), copyCause(cause.getCause()));
        copy.setStackTrace(cause.getStackTrace());
        return copy;
    }
}
