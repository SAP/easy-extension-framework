/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.repository;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@UnitTest
class RepositoryLocationTest {

    private static final Path BASE = Path.of("/data/repositories");

    @ParameterizedTest
    @ValueSource(strings = {"/shop", "shop", "shop/", "/other/../shop"})
    void resolve_locationBelowTheBase_isTheDirectory(final String location) {
        assertEquals(Path.of("/data/repositories/shop"), RepositoryLocation.resolve(BASE, location));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "", ".", "..", "/../other", "../repositories-other", "/shop/../../other"})
    void resolve_otherLocation_isRefused(final String location) {
        assertThrows(IllegalArgumentException.class, () -> RepositoryLocation.resolve(BASE, location));
    }
}
