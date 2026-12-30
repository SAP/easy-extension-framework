/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.security;

/**
 * The roles for the tab "Easy" of the administration console.
 */
public final class EasyConsoleRoles {

    /** The members of the group admingroup. */
    public static final String ADMIN = "ROLE_ADMINGROUP";
    /** The members of the group hac_console_easy_admin: may also install, reload and uninstall. */
    public static final String EASY_ADMIN = "ROLE_HAC_CONSOLE_EASY_ADMIN";
    /** The earlier name of {@link #EASY_ADMIN}, for shops that created this group on their own. */
    public static final String EASY_MANAGER = "ROLE_HAC_CONSOLE_EASY_MANAGER";
    /** The members of the group hac_console_easy_viewer: may only look. */
    public static final String EASY_VIEWER = "ROLE_HAC_CONSOLE_EASY_VIEWER";

    private EasyConsoleRoles() {
        // Only constants
    }
}
