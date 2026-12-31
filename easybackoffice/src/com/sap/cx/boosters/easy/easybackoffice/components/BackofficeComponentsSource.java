/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components;

import java.nio.file.Path;

/**
 * Where the Backoffice widgets, actions, editors, beans and classes of an installed easy extension are.
 *
 * @param extensionId       the id of the easy extension
 * @param resourceDirectory the directory <code>src/main/resources/backoffice</code>, it does not have to exist
 * @param classesDirectory  the directory <code>src/main/backoffice</code>, it does not have to exist
 * @param sharedDirectory   the directory <code>src/main/groovy</code> with the classes that the others can use, it does not have to exist
 */
public record BackofficeComponentsSource(String extensionId, Path resourceDirectory, Path classesDirectory, Path sharedDirectory) {
}
