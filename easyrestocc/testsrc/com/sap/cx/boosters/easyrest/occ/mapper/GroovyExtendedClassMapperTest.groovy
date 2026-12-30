/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.mapper

import de.hybris.bootstrap.annotations.UnitTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

import static org.junit.jupiter.api.Assertions.assertEquals
import static org.junit.jupiter.api.Assertions.assertNull

@UnitTest
class GroovyExtendedClassMapperTest {

    static class Source {}

    static class Target {}

    private final mapper = new GroovyExtendedClassMapper()

    @BeforeEach
    void addAttribute() {
        Source.metaClass.label = null
        Target.metaClass.label = null
    }

    @AfterEach
    void removeAttribute() {
        GroovySystem.metaClassRegistry.removeMetaClass(Source)
        GroovySystem.metaClassRegistry.removeMetaClass(Target)
    }

    @Test
    void map_attributeWithValue_isCopied() {
        final source = new Source()
        source.label = 'spring'
        final target = new Target()

        mapper.map(source, target, null)

        assertEquals('spring', target.label)
    }

    @Test
    void map_attributeWithoutValue_isIgnored() {
        final target = new Target()

        mapper.map(new Source(), target, null)

        assertNull(target.label)
    }
}
