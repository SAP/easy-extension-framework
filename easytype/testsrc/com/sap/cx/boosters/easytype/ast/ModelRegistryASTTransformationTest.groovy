/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.ast

import com.sap.cx.boosters.easy.core.annotations.Model
import de.hybris.bootstrap.annotations.UnitTest
import org.codehaus.groovy.control.CompilerConfiguration
import org.codehaus.groovy.control.customizers.ASTTransformationCustomizer
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

import static org.junit.jupiter.api.Assertions.assertEquals
import static org.junit.jupiter.api.Assertions.assertFalse
import static org.junit.jupiter.api.Assertions.assertNull

@UnitTest
class ModelRegistryASTTransformationTest {

    private GroovyClassLoader loader

    @BeforeEach
    void setUp() {
        def configuration = new CompilerConfiguration()
        configuration.addCompilationCustomizers(new ASTTransformationCustomizer(Model))
        loader = new GroovyClassLoader(getClass().classLoader, configuration)
    }

    @Test
    void groovyReadsThePropertiesOfAModelWithItsGetters() {
        def model = loader.parseClass('''
            class CarModel extends de.hybris.platform.core.model.ItemModel {
                de.hybris.platform.core.PK getPk() { de.hybris.platform.core.PK.fromLong(8796093054977L) }
                String getItemtype() { 'Car' }
                String getName() { 'Beetle' }
            }''').getDeclaredConstructor().newInstance()

        assertEquals(8796093054977L, model.pk.longValue)
        assertEquals('Car', model.itemtype)
        assertEquals('Beetle', model.name)
        assertEquals('CarModel', model.class.name)
    }

    @Test
    void otherClassesAreNotChanged() {
        def plain = loader.parseClass('class Plain { String name }')

        assertFalse(plain.declaredMethods.any { it.name == 'getProperty' && !it.synthetic && !it.isAnnotationPresent(groovy.transform.Internal) })
        assertNull(plain.getDeclaredConstructor().newInstance().name)
    }

}
