/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans.dsl;

import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.session.SessionService;
import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import org.apache.commons.configuration2.BaseConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.config.RuntimeBeanReference;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.web.context.support.GenericWebApplicationContext;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

    @Test
    @DisplayName("addToList(), addToMap() and addPopulator() belong to the extension that is being loaded")
    void contributions() {
        final LoadBeansService service = context.getBean(LoadBeansService.class);
        final SessionService sessionService = mock(SessionService.class);
        when(sessionService.getAttribute("extensionId")).thenReturn("helloworld");
        context.getBeanFactory().registerSingleton("sessionService", sessionService);
        final Binding binding = new Binding();
        binding.setVariable("dsl", new BeanDefinitionReaderDSL(context, false));

        new GroovyShell(getClass().getClassLoader(), binding).evaluate("""
                def beans = {
                    addToList('hooks', 'hook')
                    addToList('hooks', 'early', before: 'hook')
                    addToMap('strategies', 'key', 'strategy')
                    addPopulator('converter', 'populator', after: 'other')
                }
                beans.delegate = dsl
                beans.resolveStrategy = Closure.DELEGATE_FIRST
                beans()
                """);

        final var beanFactory = context.getDefaultListableBeanFactory();
        verify(service).addToList(beanFactory, "hooks", "hook", null, null, "helloworld");
        verify(service).addToList(beanFactory, "hooks", "early", "hook", null, "helloworld");
        verify(service).addToMap(beanFactory, "strategies", "key", "strategy", "helloworld");
        verify(service).addToList(beanFactory, "converter.populators", "populator", null, "other", "helloworld");
        assertThrows(IllegalArgumentException.class, () -> new BeanDefinitionReaderDSL(context, false).addToList(Map.of("behind", "x"), "hooks", "hook"));
    }

    @Test
    @DisplayName("registerAlias() belongs to the extension that is being loaded, in the core context and in a web context")
    void registerAliasBelongsToExtension() {
        final LoadBeansService service = context.getBean(LoadBeansService.class);
        final SessionService sessionService = mock(SessionService.class);
        when(sessionService.getAttribute("extensionId")).thenReturn("helloworld");
        context.getBeanFactory().registerSingleton("sessionService", sessionService);
        final ConfigurationService configurationService = mock(ConfigurationService.class);
        final BaseConfiguration configuration = new BaseConfiguration();
        configuration.setProperty("easy.core.beans.inject.default.applicationcontext.include.list", "/web");
        when(configurationService.getConfiguration()).thenReturn(configuration);
        context.getBeanFactory().registerSingleton("configurationService", configurationService);
        try (GenericWebApplicationContext web = new GenericWebApplicationContext()) {
            web.refresh();
            when(service.getWebApplicationContext("/web")).thenReturn(web);

            new BeanDefinitionReaderDSL(context, false).registerAlias("car", "vehicle");

            verify(service).replaceBean(context.getDefaultListableBeanFactory(), "car", "vehicle", "helloworld");
            verify(service).replaceBean(web.getDefaultListableBeanFactory(), "car", "vehicle", "helloworld");
        }
    }
}
