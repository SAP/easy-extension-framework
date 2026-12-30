/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans.dsl

import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import de.hybris.bootstrap.annotations.UnitTest
import de.hybris.platform.servicelayer.config.ConfigurationService
import de.hybris.platform.servicelayer.session.SessionService
import org.apache.commons.configuration2.BaseConfiguration
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.config.RuntimeBeanReference
import org.springframework.beans.factory.support.RootBeanDefinition
import org.springframework.context.support.GenericApplicationContext
import org.springframework.web.context.support.GenericWebApplicationContext

import static org.junit.jupiter.api.Assertions.*
import static org.mockito.Mockito.atLeastOnce
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.never
import static org.mockito.Mockito.reset
import static org.mockito.Mockito.verify
import static org.mockito.Mockito.when

/**
 * Unit tests for references between beans in <code>EasyBeans.groovy</code>.
 */
@UnitTest
@DisplayName("BeanDefinitionReaderDSL Tests")
class BeanDefinitionReaderDSLTest {

    private GenericApplicationContext context

    static class Engine {
    }

    static class Car {
        Engine engine

        Car() {}

        Car(Engine engine) {
            this.engine = engine
        }
    }

    static class Garage {
        List<Object> cars
        Map<Object, Object> engines
    }

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext()
        context.getBeanFactory().registerSingleton("loadBeansService", mock(LoadBeansService))
        context.refresh()
    }

    @AfterEach
    void tearDown() {
        context.close()
    }

    @ParameterizedTest(name = "webContext = {0}")
    @ValueSource(booleans = [false, true])
    @DisplayName("ref() returns a reference to the bean, in the core context and in a web context")
    void refReturnsReference(boolean webContext) {
        RuntimeBeanReference reference = new BeanDefinitionReaderDSL(context, webContext).ref("engine")

        assertEquals("engine", reference.getBeanName())
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = ["car(Car, ref('engine'))", "car(Car) { engine = ref('engine') }"])
    @DisplayName("ref() works as constructor argument and as property value")
    void refIsResolved(String definition) {
        def binding = new Binding()
        binding.setVariable("dsl", new BeanDefinitionReaderDSL(context, false))
        binding.setVariable("Engine", Engine)
        binding.setVariable("Car", Car)

        new GroovyShell(getClass().getClassLoader(), binding).evaluate("""
                def beans = { engine(Engine); ${definition} }
                beans.delegate = dsl
                beans.resolveStrategy = Closure.DELEGATE_FIRST
                beans()
                """)

        assertNotNull(context.getBean("car", Car).getEngine())
        assertSame(context.getBean("engine"), context.getBean("car", Car).getEngine())
    }

    @Test
    @DisplayName("a bean has its lists and maps as soon as it is defined, with plain values and with references")
    void listsAndMaps() {
        def binding = new Binding()
        binding.setVariable("dsl", new BeanDefinitionReaderDSL(context, false))
        binding.setVariable("context", context)
        binding.setVariable("Engine", Engine)
        binding.setVariable("Garage", Garage)

        def usedAtOnce = new GroovyShell(getClass().getClassLoader(), binding).evaluate("""
                def used = null
                def beans = {
                    engine(Engine)
                    garage(Garage) {
                        cars = ['plain', ref('engine')]
                        engines = [(String): ref('engine'), plain: 'value']
                    }
                    used = context.getBean('garage')
                }
                beans.delegate = dsl
                beans.resolveStrategy = Closure.DELEGATE_FIRST
                beans()
                used
                """) as Garage

        def engine = context.getBean("engine")
        assertEquals(["plain", engine], usedAtOnce.cars)
        assertEquals([(String): engine, plain: "value"], usedAtOnce.engines)
    }

    @Test
    @DisplayName("ref() to a missing bean fails when the bean is created, not when it is defined")
    void refToMissingBean() {
        assertEquals("missing", new BeanDefinitionReaderDSL(context, false).ref("missing").getBeanName())
    }

    @Test
    @DisplayName("addToList(), addToMap() and addPopulator() belong to the extension that is being loaded")
    void contributions() {
        def service = context.getBean(LoadBeansService)
        def sessionService = mock(SessionService)
        when(sessionService.getAttribute("extensionId")).thenReturn("helloworld")
        context.getBeanFactory().registerSingleton("sessionService", sessionService)
        def binding = new Binding()
        binding.setVariable("dsl", new BeanDefinitionReaderDSL(context, false))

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
                """)

        def beanFactory = context.getDefaultListableBeanFactory()
        verify(service).addToList(beanFactory, "hooks", "hook", null, null, "helloworld")
        verify(service).addToList(beanFactory, "hooks", "early", "hook", null, "helloworld")
        verify(service).addToMap(beanFactory, "strategies", "key", "strategy", "helloworld")
        verify(service).addToList(beanFactory, "converter.populators", "populator", null, "other", "helloworld")
        assertThrows(IllegalArgumentException) { new BeanDefinitionReaderDSL(context, false).addToList([behind: 'x'], "hooks", "hook") }
    }

    @Test
    @DisplayName("registerAlias() belongs to the extension that is being loaded, in the core context and in a web context")
    void registerAliasBelongsToExtension() {
        def service = context.getBean(LoadBeansService)
        def sessionService = mock(SessionService)
        when(sessionService.getAttribute("extensionId")).thenReturn("helloworld")
        context.getBeanFactory().registerSingleton("sessionService", sessionService)
        def configurationService = mock(ConfigurationService)
        def configuration = new BaseConfiguration()
        configuration.setProperty("easy.core.beans.inject.default.applicationcontext.include.list", "/web")
        when(configurationService.getConfiguration()).thenReturn(configuration)
        context.getBeanFactory().registerSingleton("configurationService", configurationService)
        def web = new GenericWebApplicationContext()
        web.refresh()
        when(service.getWebApplicationContext("/web")).thenReturn(web)

        new BeanDefinitionReaderDSL(context, false).registerAlias("car", "vehicle")

        verify(service).replaceBean(context.getDefaultListableBeanFactory(), "car", "vehicle", "helloworld")
        verify(service).replaceBean(web.getDefaultListableBeanFactory(), "car", "vehicle", "helloworld")

        // Installed again: the web context has a definition of the last installation until its own turn
        reset(service)
        when(service.getWebApplicationContext("/web")).thenReturn(web)
        web.registerBeanDefinition("car", new RootBeanDefinition(Car))

        new BeanDefinitionReaderDSL(context, false).registerAlias("car", "vehicle")

        verify(service).replaceBean(context.getDefaultListableBeanFactory(), "car", "vehicle", "helloworld")
        verify(service, never()).replaceBean(web.getDefaultListableBeanFactory(), "car", "vehicle", "helloworld")

        web.getBeanFactory().registerSingleton("loadBeansService", service)
        web.getBeanFactory().registerSingleton("sessionService", sessionService)
        web.getBeanFactory().registerSingleton("configurationService", configurationService)
        new BeanDefinitionReaderDSL(web, true).registerAlias("car", "vehicle")

        verify(service, atLeastOnce()).replaceBean(web.getDefaultListableBeanFactory(), "car", "vehicle", "helloworld")

        web.close()
    }
}
