/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components;

/**
 * Remembers the easy extensions of this node that have Backoffice components. It belongs to the core context and outlives the context of the Backoffice,
 * which can be created again while the system is running.
 */
public interface BackofficeComponentsRegistry {

    /**
     * Installs the components of an extension, or replaces those of its last version. If this fails, the last version stays in use.
     *
     * @param source         the files of the extension
     * @param checkWidgetTree whether its changes must fit to the current widget tree
     * @return whether the extension has components
     */
    boolean install(BackofficeComponentsSource source, boolean checkWidgetTree);

    /**
     * Removes the components of an extension.
     *
     * @param extensionId the id of the easy extension
     * @return whether the extension had components
     */
    boolean uninstall(String extensionId);

    /**
     * Connects the context of the Backoffice, which gets all installed components at once.
     *
     * @param installer the installer of the context
     */
    void connect(BackofficeComponentsInstaller installer);

    /**
     * Disconnects a context that is closed.
     *
     * @param installer the installer of the context
     */
    void disconnect(BackofficeComponentsInstaller installer);

    /**
     * @return a number that changes with each change of the components
     */
    long getGeneration();

}
