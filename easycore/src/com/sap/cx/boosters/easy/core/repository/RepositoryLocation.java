/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.repository;

import java.nio.file.Path;

/**
 * Finds the directory of a repository. The location comes from the item in the database.
 */
public final class RepositoryLocation {

    private RepositoryLocation() {
        // Only a static method
    }

    /**
     * Gets the directory for a location.
     *
     * @param baseDirectory the directory of all repositories
     * @param location      the location of one repository
     * @return the directory below the base directory
     * @throws IllegalArgumentException if the location is the base directory itself or leaves it
     */
    public static Path resolve(final Path baseDirectory, final String location) {
        final Path base = baseDirectory.toAbsolutePath().normalize();
        final Path directory = Path.of(base.toString(), location).normalize();
        if (directory.equals(base) || !directory.startsWith(base)) {
            throw new IllegalArgumentException(String.format("The location '%s' is not a directory below the directory of the repositories.", location));
        }
        return directory;
    }
}
