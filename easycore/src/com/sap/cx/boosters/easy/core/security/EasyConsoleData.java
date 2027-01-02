/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.security;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Set;

/**
 * Leaves out what only users who may install extensions need: the login of a repository and the configuration of an extension.
 */
public final class EasyConsoleData {

    private static final Set<String> INSTALLERS = Set.of(EasyConsoleRoles.ADMIN, EasyConsoleRoles.EASY_ADMIN, EasyConsoleRoles.EASY_MANAGER);

    private EasyConsoleData() {
        // Only static methods
    }

    /**
     * Prepares repositories and their extensions for the current user.
     *
     * @param repositories the repositories, which are changed
     * @return the same repositories
     */
    public static List<EasyRepository> forCurrentUser(final List<EasyRepository> repositories) {
        if (!mayInstall()) {
            repositories.forEach(repository -> {
                repository.setReadOnly(true);
                repository.setLogin(null);
                CollectionUtils.emptyIfNull(repository.getExtensions()).forEach(extension -> extension.setConfiguration(null));
            });
        } else {
            repositories.forEach(repository -> CollectionUtils.emptyIfNull(repository.getExtensions()).forEach(EasyConsoleData::hideSecrets));
        }
        return repositories;
    }

    /**
     * Prepares an extension for the current user.
     *
     * @param extension the extension, which is changed
     * @return the same extension
     */
    public static EasyExtension forCurrentUser(final EasyExtension extension) {
        if (!mayInstall()) {
            extension.setConfiguration(null);
        } else {
            hideSecrets(extension);
        }
        return extension;
    }

    /** The console only learns that there is a value, and can keep it. */
    private static void hideSecrets(final EasyExtension extension) {
        final EasySettings settings = new EasySettings(extension.getConfigurationSchema(), extension.getConfiguration());
        extension.setConfiguration(settings.getVisible());
        extension.setHiddenSettings(List.copyOf(settings.getHiddenNames()));
    }

    private static boolean mayInstall() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream().anyMatch(authority -> INSTALLERS.contains(authority.getAuthority()));
    }
}
