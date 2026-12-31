/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The files with Backoffice configurations of the easy extensions that this node has loaded. A reset of the Backoffice configuration throws away the entries
 * of these files, and they are added again from here. It belongs to the core context, because it must outlive the context of the Backoffice.
 */
public class BackofficeConfigurationFiles {

    /** In the order of the installation. An update keeps the place. */
    private final Map<String, List<Path>> files = new LinkedHashMap<>();

    /**
     * Replaces the files of an extension.
     *
     * @param extensionId the id of the extension
     * @param paths       the files of the installed version, can be empty
     */
    public synchronized void put(final String extensionId, final List<Path> paths) {
        files.put(extensionId, List.copyOf(paths));
    }

    /**
     * Forgets the files of an extension that is uninstalled.
     *
     * @param extensionId the id of the extension
     */
    public synchronized void remove(final String extensionId) {
        files.remove(extensionId);
    }

    /**
     * @return a copy with the files of each extension
     */
    public synchronized Map<String, List<Path>> getAll() {
        return new LinkedHashMap<>(files);
    }

}
