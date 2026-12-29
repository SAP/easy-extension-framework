/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans.dsl;

import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService;
import de.hybris.bootstrap.annotations.UnitTest;
import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.config.RuntimeBeanReference;
import org.springframework.context.support.GenericApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Unit tests for references between beans in <code>EasyBeans.groovy</code>.
 */
@UnitTest
@DisplayName("BeanDefinitionReaderDSL Tests")
class BeanDefinitionReaderDSLTest {

    private GenericApplicationContext context;

    public static class Engine {
    }

    public static class Car {
        private Engine engine;

        public Car() {
        }

        public Car(final Engine engine) {
            this.engine = engine;
        }

        public Engine getEngine() {
            return engine;
        }

        public void setEngine(final Engine engine) {
            this.engine = engine;
        }
    }

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext();
        context.getBeanFactory().registerSingleton("loadBeansService", mock(LoadBeansService.class));
        context.refresh();
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @ParameterizedTest(name = "webContext = {0}")
    @ValueSource(booleans = {false, true})
    @DisplayName("ref() returns a reference to the bean, in the core context and in a web context")
    void refReturnsReference(final boolean webContext) {
        final RuntimeBeanReference reference = new BeanDefinitionReaderDSL(context, webContext).ref("engine");

        assertEquals("engine", reference.getBeanName());
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"car(Car, ref('engine'))", "car(Car) { engine = ref('engine') }"})
    @DisplayName("ref() works as constructor argument and as property value")
    void refIsResolved(final String definition) {
        final Binding binding = new Binding();
        binding.setVariable("dsl", new BeanDefinitionReaderDSL(context, false));
        binding.setVariable("Engine", Engine.class);
        binding.setVariable("Car", Car.class);

        new GroovyShell(getClass().getClassLoader(), binding).evaluate("""
                def beans = { engine(Engine); %s }
                beans.delegate = dsl
                beans.resolveStrategy = Closure.DELEGATE_FIRST
                beans()
                """.formatted(definition));

        assertNotNull(context.getBean("car", Car.class).getEngine());
        assertSame(context.getBean("engine"), context.getBean("car", Car.class).getEngine());
    }

    @Test
    @DisplayName("ref() to a missing bean fails when the bean is created, not when it is defined")
    void refToMissingBean() {
        assertEquals("missing", new BeanDefinitionReaderDSL(context, false).ref("missing").getBeanName());
    }
}
