/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.security;

import com.sap.cx.boosters.easy.core.git.GitAddress;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import org.apache.commons.lang3.StringUtils;

import java.util.Collection;
import java.util.Comparator;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Takes secrets out of texts that are shown to a caller.
 */
public final class EasySecrets {

    private static final String HIDDEN = "***";

    /** Shorter values, such as "1" or "no", are also a part of many other words */
    private static final int MIN_VALUE_LENGTH = 4;

    private EasySecrets() {
        // Only static methods
    }

    /**
     * Removes the login and the secret of a repository from a text: Git names the address in its errors.
     *
     * @param text       the text, may be null
     * @param repository the repository
     * @return the text without them
     */
    public static String hide(final String text, final EasyRepositoryModel repository) {
        String result = GitAddress.withoutLogin(text);
        if (null != result && repository instanceof EasyGitRepositoryModel gitRepository) {
            result = StringUtils.replace(result, StringUtils.trimToEmpty(gitRepository.getSecret()), HIDDEN);
            result = hideLogin(result, StringUtils.trimToEmpty(gitRepository.getLogin()));
        }
        return result;
    }

    /**
     * Removes values from a text.
     *
     * @param text   the text, may be null
     * @param values the values
     * @return the text without them
     */
    public static String hide(final String text, final Collection<String> values) {
        String result = text;
        // The longest first, because one value can be a part of another
        for (final String value : values.stream().filter(Objects::nonNull).filter(value -> value.length() >= MIN_VALUE_LENGTH)
                .sorted(Comparator.comparingInt(String::length).reversed()).toList()) {
            result = StringUtils.replace(result, value, HIDDEN);
        }
        return result;
    }

    /**
     * Only whole words, because a login such as "git" is also a part of other words.
     */
    private static String hideLogin(final String text, final String login) {
        return login.isEmpty() ? text : text.replaceAll("(?<!\\w)" + Pattern.quote(login) + "(?!\\w)", Matcher.quoteReplacement(HIDDEN));
    }
}
