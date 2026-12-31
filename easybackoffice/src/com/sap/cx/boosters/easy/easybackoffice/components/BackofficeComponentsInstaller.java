/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components;

import java.util.List;

/**
 * Puts the widgets and the other components of easy extensions into the running Backoffice. The implementation is in the web context of the Backoffice,
 * because only its class loader knows the classes of the Backoffice framework.
 */
public interface BackofficeComponentsInstaller {

    /**
     * Installs the components of an extension, or replaces those of its last version. If this fails, the last version stays in use.
     *
     * @param source         the files of the extension
     * @param checkWidgetTree whether its changes must fit to the current widget tree. At a start they are taken as they are, and what doesn't fit is
     *                        left out, because nobody waits for the result
     */
    void install(BackofficeComponentsSource source, boolean checkWidgetTree);

    /**
     * Removes the components of an extension. It does nothing if there are none.
     *
     * @param extensionId the id of the easy extension
     */
    void uninstall(String extensionId);

    /**
     * Installs everything again, for example because the context of the Backoffice is new. An extension with an error is left out.
     *
     * @param sources all extensions with components, in the order of their installation
     */
    void installAll(List<BackofficeComponentsSource> sources);

}
