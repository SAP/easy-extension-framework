/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.ListFactoryBean;
import org.springframework.beans.factory.config.RuntimeBeanReference;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.beans.factory.support.ManagedList;
import org.springframework.beans.factory.support.ManagedMap;
import org.springframework.context.support.GenericApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for beans that take the place of other beans, with real application contexts.
 */
@UnitTest
@DisplayName("BeanReplacements Tests")
class BeanReplacementsTest {

    private static final String A = "extensionA";
    private static final String B = "extensionB";

    private GenericApplicationContext core;
    private DefaultListableBeanFactory beans;
    private boolean fail;
    private BeanReplacements replacements;

    public interface Engine {
    }

    public static class Petrol implements Engine {
    }

    public static class Electric implements Engine {
    }

    /** Calls the engine that it replaces */
    public static class Turbo implements Engine {
        private Engine inner;

        public void setInner(final Engine inner) {
            this.inner = inner;
        }
    }

    /** Has the engine in its superclass, as many beans of SAP Commerce */
    public abstract static class Vehicle {
        private Engine engine;
        private List<Engine> engines;
        private Map<String, Engine> byName;

        public void setEngine(final Engine engine) {
            this.engine = engine;
        }

        public void setEngines(final List<Engine> engines) {
            this.engines = engines;
        }

        public void setByName(final Map<String, Engine> byName) {
            this.byName = byName;
        }
    }

    public static class Car extends Vehicle {
    }

    public static class ImmutableCar extends Vehicle {
        @Override
        public void setEngines(final List<Engine> engines) {
            super.setEngines(List.copyOf(engines));
        }

        @Override
        public void setByName(final Map<String, Engine> byName) {
            super.setByName(Map.copyOf(byName));
        }
    }

    public static class Boat {
        private final Engine engine;

        public Boat(final Engine engine) {
            this.engine = engine;
        }
    }

    public static class Garage {
        private Map<String, Vehicle> vehicles;

        public void setVehicles(final Map<String, Vehicle> vehicles) {
            this.vehicles = vehicles;
        }
    }

    /** Only takes one class */
    public static class Oldtimer {
        private final Petrol engine;

        public Oldtimer(final Petrol engine) {
            this.engine = engine;
        }
    }

    /** Does not keep the engine */
    public static class Label {
        private final String text;

        public Label(final Engine engine) {
            this.text = engine.getClass().getSimpleName();
        }
    }

    @BeforeEach
    void setUp() {
        fail = true;
        replacements = new BeanReplacements(() -> fail);
        core = new GenericApplicationContext();
        beans = core.getDefaultListableBeanFactory();
        beans.registerBeanDefinition("defaultEngine", define(Petrol.class).getBeanDefinition());
        beans.registerAlias("defaultEngine", "engine");
        beans.registerBeanDefinition("otherEngine", define(Petrol.class).getBeanDefinition());
    }

    @AfterEach
    void tearDown() {
        core.close();
    }

    private static BeanDefinitionBuilder define(final Class<?> type) {
        return BeanDefinitionBuilder.genericBeanDefinition(type);
    }

    private void start(final String name, final BeanDefinitionBuilder bean) {
        beans.registerBeanDefinition(name, bean.getBeanDefinition());
        core.refresh();
    }

    private Engine install(final String extensionId, final String name, final Class<? extends Engine> type) {
        beans.registerBeanDefinition(name, define(type).getBeanDefinition());
        replacements.replace(beans, name, "engine", extensionId);
        return beans.getBean(name, Engine.class);
    }

    private static ManagedList<Object> list(final String... names) {
        final ManagedList<Object> list = new ManagedList<>();
        for (final String name : names) {
            list.add(new RuntimeBeanReference(name));
        }
        return list;
    }

    private Vehicle car() {
        return beans.getBean("car", Vehicle.class);
    }

    @Test
    @DisplayName("replaces a property and brings the original back")
    void property() {
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        final Engine original = car().engine;

        final Engine electric = install(A, "electric", Electric.class);
        assertSame(electric, car().engine);
        assertSame(electric, beans.getBean("engine"));

        replacements.unload(A);
        assertSame(original, car().engine);
        assertSame(original, beans.getBean("engine"));
    }

    @Test
    @DisplayName("replaces a final field that was set by the constructor")
    void constructor() {
        start("boat", define(Boat.class).addConstructorArgReference("engine"));
        final Boat boat = beans.getBean(Boat.class);
        final Engine original = boat.engine;

        assertSame(install(A, "electric", Electric.class), boat.engine);

        replacements.unload(A);
        assertSame(original, boat.engine);
    }

    @Test
    @DisplayName("fails before anything is changed if a bean can't take the new one, and names it")
    void unsupported() {
        beans.registerBeanDefinition("car", define(Car.class).addPropertyReference("engine", "engine").getBeanDefinition());
        beans.registerBeanDefinition("label", define(Label.class).addConstructorArgReference("engine").getBeanDefinition());
        start("oldtimer", define(Oldtimer.class).addConstructorArgReference("engine"));
        final Engine original = car().engine;

        final var exception = assertThrows(EasyExtensionTaskProcessingException.class, () -> install(A, "electric", Electric.class));

        assertTrue(exception.getMessage().contains("oldtimer") && exception.getMessage().contains("label"), exception.getMessage());
        assertFalse(exception.getMessage().contains("car"), exception.getMessage());
        assertSame(original, car().engine);
        assertSame(original, beans.getBean("engine"));

        fail = false;
        final Engine electric = install(A, "electric", Electric.class);
        assertSame(electric, car().engine);
        assertSame(original, beans.getBean(Oldtimer.class).engine);
        replacements.unload(A);
        assertSame(original, car().engine);
    }

    @Test
    @DisplayName("replaces the right elements of a list, whatever their position")
    void list() {
        for (final Class<?> type : List.of(Car.class, ImmutableCar.class)) {
            for (final List<String> names : List.of(List.of("engine", "otherEngine"), List.of("otherEngine", "engine", "otherEngine"),
                    List.of("otherEngine", "otherEngine", "engine"), List.of("engine", "otherEngine", "defaultEngine"))) {
                tearDown();
                setUp();
                start("car", define(type).addPropertyValue("engines", list(names.toArray(String[]::new))));
                final Engine original = beans.getBean("engine", Engine.class);
                final Engine other = beans.getBean("otherEngine", Engine.class);

                for (int round = 0; round < 3; round++) {
                    final Engine electric = install(A, "electric", Electric.class);
                    assertEquals(names.stream().map(name -> name.equals("otherEngine") ? other : electric).toList(), car().engines);
                }

                replacements.unload(A);
                assertEquals(names.stream().map(name -> name.equals("otherEngine") ? other : original).toList(), car().engines);
            }
        }
    }

    @Test
    @DisplayName("replaces the values of a map, also of one that can't be changed")
    void map() {
        for (final Class<?> type : List.of(Car.class, ImmutableCar.class)) {
            tearDown();
            setUp();
            final ManagedMap<Object, Object> map = new ManagedMap<>();
            map.put("first", new RuntimeBeanReference("engine"));
            map.put("second", new RuntimeBeanReference("otherEngine"));
            start("car", define(type).addPropertyValue("byName", map));
            final Engine original = beans.getBean("engine", Engine.class);
            final Engine other = beans.getBean("otherEngine", Engine.class);

            assertEquals(Map.of("first", install(A, "electric", Electric.class), "second", other), car().byName);

            replacements.unload(A);
            assertEquals(Map.of("first", original, "second", other), car().byName);
        }
    }

    @Test
    @DisplayName("replaces an element of a list that is a bean itself, for all beans that share it")
    void sharedList() {
        beans.registerBeanDefinition("engines", define(ListFactoryBean.class).addPropertyValue("sourceList", list("otherEngine", "engine")).getBeanDefinition());
        start("car", define(Car.class).addPropertyReference("engines", "engines"));

        final Engine electric = install(A, "electric", Electric.class);

        assertSame(electric, car().engines.get(1));
        assertSame(car().engines, beans.getBean("engines"));
    }

    @Test
    @DisplayName("replaces the bean behind a proxy")
    void proxy() {
        core.refresh();
        final Car car = new Car();
        car.setEngine(beans.getBean("engine", Engine.class));
        final ProxyFactory factory = new ProxyFactory(car);
        factory.setProxyTargetClass(true);
        beans.registerSingleton("car", factory.getProxy());
        beans.registerDependentBean("defaultEngine", "car");

        assertSame(install(A, "electric", Electric.class), ((Vehicle) car).engine);
    }

    @Test
    @DisplayName("does not create beans, these get the new one from Spring")
    void lazy() {
        start("car", define(Car.class).addPropertyReference("engine", "engine").setLazyInit(true));

        final Engine electric = install(A, "electric", Electric.class);

        assertFalse(beans.containsSingleton("car"));
        assertSame(electric, car().engine);
    }

    @Test
    @DisplayName("replaces prototypes, each bean has its own instance")
    void prototype() {
        beans.getBeanDefinition("defaultEngine").setScope(BeanDefinition.SCOPE_PROTOTYPE);
        start("car", define(Car.class).addPropertyReference("engine", "engine"));

        assertSame(install(A, "electric", Electric.class), car().engine);

        replacements.unload(A);
        assertInstanceOf(Petrol.class, car().engine);
    }

    @Test
    @DisplayName("two extensions, uninstalled in both orders")
    void twoExtensions() {
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        final Engine original = car().engine;

        final Engine first = install(A, "electric", Electric.class);
        install(B, "petrol", Petrol.class);
        replacements.unload(B);
        assertSame(first, car().engine);
        replacements.unload(A);
        assertSame(original, car().engine);

        install(A, "electric", Electric.class);
        final Engine second = install(B, "petrol", Petrol.class);
        replacements.unload(A);
        assertSame(second, car().engine);
        assertSame(second, beans.getBean("engine"));
        replacements.unload(B);
        assertSame(original, car().engine);
        assertSame(original, beans.getBean("engine"));
    }

    @Test
    @DisplayName("an extension that is loaded again keeps its position below a later one")
    void reloadBelow() {
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        install(A, "electric", Electric.class);
        final Engine second = install(B, "petrol", Petrol.class);

        final Engine reloaded = install(A, "electric", Electric.class);

        assertSame(second, car().engine);
        assertSame(second, beans.getBean("engine"));
        replacements.unload(B);
        assertSame(reloaded, car().engine);
    }

    @Test
    @DisplayName("a bean can call the one it replaces, through reloads and uninstallations")
    void wrapper() {
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        final Engine original = car().engine;
        for (int round = 0; round < 2; round++) {
            beans.registerBeanDefinition("turboA", define(Turbo.class).addPropertyReference("inner", "engine").getBeanDefinition());
            replacements.replace(beans, "turboA", "engine", A);
            assertSame(original, ((Turbo) car().engine).inner);
        }
        beans.registerBeanDefinition("turboB", define(Turbo.class).addPropertyReference("inner", "engine").getBeanDefinition());
        replacements.replace(beans, "turboB", "engine", B);
        final Turbo top = (Turbo) car().engine;
        assertSame(beans.getBean("turboA"), top.inner);

        replacements.unload(A);
        assertSame(top, car().engine);
        assertSame(original, top.inner);

        replacements.unload(B);
        assertSame(original, car().engine);
    }

    /** As in EasyBeans.groovy: defines the bean again, which discards the old one and all that were created with it */
    private Turbo wrap(final String extensionId, final String name) {
        beans.registerBeanDefinition(name, define(Turbo.class).addPropertyReference("inner", "engine").getBeanDefinition());
        replacements.replace(beans, name, "engine", extensionId);
        return beans.getBean(name, Turbo.class);
    }

    /** What the engine in use passes on to, by the names of the beans. Ends at a circle. */
    private List<String> chain() {
        final List<String> names = new ArrayList<>();
        Engine engine = beans.getBean("engine", Engine.class);
        while (engine != null && names.size() < 5) {
            final Engine current = engine;
            names.add(List.of("turboA", "turboB", "turboC", "defaultEngine").stream().filter(name -> beans.getSingleton(name) == current).findFirst().orElse("unknown"));
            engine = engine instanceof Turbo turbo ? turbo.inner : null;
        }
        return names;
    }

    @Test
    @DisplayName("a bean below others is loaded again, and each one still calls the one below it")
    void wrapperBelow() {
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        wrap(A, "turboA");
        wrap(B, "turboB");
        wrap("c", "turboC");

        for (final String extensionId : List.of(A, B, A)) {
            replacements.startLoading(extensionId);
            wrap(extensionId, extensionId.equals(A) ? "turboA" : "turboB");
            replacements.finishLoading(extensionId, true);

            assertEquals(List.of("turboC", "turboB", "turboA", "defaultEngine"), chain());
            assertSame(beans.getBean("engine"), car().engine, "the others hold the bean that is in use");
        }

        replacements.unload("c");
        assertEquals(List.of("turboB", "turboA", "defaultEngine"), chain());
        assertSame(beans.getBean("engine"), car().engine);
    }

    @Test
    @DisplayName("an extension that was uninstalled and comes back calls the others and is not called by them")
    void wrapperComesBack() {
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        wrap(A, "turboA");
        wrap(B, "turboB");
        replacements.unload(A);
        assertEquals(List.of("turboB", "defaultEngine"), chain());

        replacements.startLoading(A);
        wrap(A, "turboA");
        replacements.finishLoading(A, true);

        assertEquals(List.of("turboA", "turboB", "defaultEngine"), chain());
        assertSame(beans.getBean("engine"), car().engine);
    }

    @Test
    @DisplayName("somebody asks for the bean while it is being loaded again, and it does not get itself")
    void wrapperTooEarly() {
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        wrap(A, "turboA");
        wrap(B, "turboB");

        for (final String name : List.of("turboB", "turboA")) {
            final String extensionId = name.equals("turboA") ? A : B;
            replacements.startLoading(extensionId);
            beans.registerBeanDefinition(name, define(Turbo.class).addPropertyReference("inner", "engine").getBeanDefinition());
            beans.getBean("engine");
            beans.getBean(name);
            replacements.replace(beans, name, "engine", extensionId);
            replacements.finishLoading(extensionId, true);

            assertEquals(List.of("turboB", "turboA", "defaultEngine"), chain());
            assertSame(beans.getBean("engine"), car().engine);
        }
    }

    @Test
    @DisplayName("an extension only defines a bean again that a replacement of another one uses")
    void usedByReplacement() {
        beans.registerBeanDefinition("part", define(Petrol.class).getBeanDefinition());
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        beans.registerBeanDefinition("turboB", define(Turbo.class).addPropertyReference("inner", "engine").getBeanDefinition());
        beans.getBeanDefinition("turboB").setDependsOn("part");
        replacements.replace(beans, "turboB", "engine", B);

        replacements.startLoading(A);
        beans.registerBeanDefinition("part", define(Electric.class).getBeanDefinition());
        replacements.finishLoading(A, true);

        assertEquals(List.of("turboB", "defaultEngine"), chain());
        assertSame(beans.getBean("engine"), car().engine);
    }

    @Test
    @DisplayName("an extension fails after it has defined its bean again, and nothing calls itself")
    void wrapperFails() {
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        final Turbo old = wrap(A, "turboA");
        wrap(B, "turboB");

        replacements.startLoading(A);
        beans.registerBeanDefinition("turboA", define(Turbo.class).addPropertyReference("inner", "engine").getBeanDefinition());
        assertSame(beans.getBean("engine"), beans.getBean("turboB"), "somebody asks for the bean in between");
        replacements.finishLoading(A, false);

        assertEquals(List.of("turboB", "turboA", "defaultEngine"), chain());
        assertSame(old, beans.getBean("turboA"), "the one from before");
        assertSame(beans.getBean("engine"), car().engine);
    }

    @Test
    @DisplayName("each context has its own original, also under the same name")
    void twoContexts() {
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        final Engine original = car().engine;
        try (GenericApplicationContext web = new GenericApplicationContext(core)) {
            final DefaultListableBeanFactory webBeans = web.getDefaultListableBeanFactory();
            webBeans.registerBeanDefinition("engine", define(Petrol.class).getBeanDefinition());
            webBeans.registerBeanDefinition("webCar", define(Car.class).addPropertyReference("engine", "engine").getBeanDefinition());
            web.refresh();
            final Vehicle webCar = web.getBean("webCar", Vehicle.class);
            final Engine webOriginal = webCar.engine;
            assertNotSame(original, webOriginal);

            final Engine electric = install(A, "electric", Electric.class);
            replacements.replace(webBeans, "electric", "engine", A);
            assertSame(electric, webCar.engine);

            replacements.unload(A);
            assertSame(original, car().engine);
            assertSame(webOriginal, webCar.engine);
            assertSame(webOriginal, web.getBean("engine"));
        }
    }

    @Test
    @DisplayName("replaces a bean of the parent context in the beans of a web context")
    void beanOfParent() {
        core.refresh();
        final Engine original = beans.getBean("engine", Engine.class);
        try (GenericApplicationContext web = new GenericApplicationContext(core)) {
            final DefaultListableBeanFactory webBeans = web.getDefaultListableBeanFactory();
            webBeans.registerBeanDefinition("webCar", define(Car.class).addPropertyReference("engine", "engine").getBeanDefinition());
            webBeans.registerBeanDefinition("webBoat", define(Boat.class).addConstructorArgReference("defaultEngine").getBeanDefinition());
            web.refresh();

            final Engine electric = install(A, "electric", Electric.class);
            replacements.replace(webBeans, "electric", "engine", A);
            assertSame(electric, web.getBean("webCar", Vehicle.class).engine);
            assertSame(electric, web.getBean(Boat.class).engine);

            replacements.unload(A);
            assertSame(original, web.getBean("webCar", Vehicle.class).engine);
            assertSame(original, web.getBean("engine"));
        }
    }

    @Test
    @DisplayName("replaces a bean of the parent context that was loaded again after the web context has started")
    void beanOfParentLoadedAgain() {
        core.refresh();
        final Engine original = beans.getBean("engine", Engine.class);
        install(A, "electric", Electric.class);
        try (GenericApplicationContext web = new GenericApplicationContext(core)) {
            final DefaultListableBeanFactory webBeans = web.getDefaultListableBeanFactory();
            webBeans.registerBeanDefinition("webCar", define(Car.class).addPropertyReference("engine", "engine").getBeanDefinition());
            web.refresh();

            final Engine electric = install(A, "electric", Electric.class);
            replacements.replace(webBeans, "electric", "engine", A);
            assertSame(electric, web.getBean("webCar", Vehicle.class).engine);

            replacements.unload(A);
            assertSame(original, web.getBean("webCar", Vehicle.class).engine);
        }
    }

    @Test
    @DisplayName("a closed context is forgotten")
    void closedContext() {
        final GenericApplicationContext web = new GenericApplicationContext(core);
        core.refresh();
        web.refresh();
        install(A, "electric", Electric.class);
        replacements.replace(web.getDefaultListableBeanFactory(), "electric", "engine", A);
        web.close();

        replacements.unload(A);

        assertInstanceOf(Petrol.class, beans.getBean("engine"));
    }

    @Test
    @DisplayName("a new version without the alias takes it back, a failed one keeps what was there before")
    void loading() {
        beans.registerBeanDefinition("special", define(Petrol.class).getBeanDefinition());
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        final Engine original = car().engine;

        replacements.startLoading(A);
        install(A, "electric", Electric.class);
        replacements.finishLoading(A, false);
        assertSame(original, car().engine, "a failed installation");

        replacements.startLoading(A);
        final Engine electric = install(A, "electric", Electric.class);
        replacements.finishLoading(A, true);
        assertSame(electric, car().engine);

        replacements.startLoading(A);
        replacements.replace(beans, "electric", "special", A);
        replacements.finishLoading(A, false);
        assertSame(electric, car().engine, "a failed reload");
        assertNotSame(electric, beans.getBean("special"));

        replacements.startLoading(A);
        replacements.finishLoading(A, true);
        assertSame(original, car().engine, "a version without the alias");
    }

    @Test
    @DisplayName("a name that did not exist before is gone after the uninstallation")
    void newName() {
        core.refresh();
        beans.registerBeanDefinition("electric", define(Electric.class).getBeanDefinition());

        replacements.replace(beans, "electric", "newName", A);
        assertSame(beans.getBean("electric"), beans.getBean("newName"));

        replacements.unload(A);
        assertFalse(beans.containsBean("newName"));
    }

    @Test
    @DisplayName("replaces a bean in the instances of a prototype that another bean already holds")
    void heldPrototypes() {
        beans.registerBeanDefinition("car", define(Car.class).setScope("prototype").addPropertyReference("engine", "engine").getBeanDefinition());
        beans.registerBeanDefinition("otherCar", define(Car.class).setScope("prototype").addPropertyReference("engine", "otherEngine").getBeanDefinition());
        final Map<String, Object> vehicles = new ManagedMap<>();
        vehicles.put("first", new RuntimeBeanReference("car"));
        vehicles.put("second", new RuntimeBeanReference("car"));
        vehicles.put("other", new RuntimeBeanReference("otherCar"));
        start("garage", define(Garage.class).addPropertyValue("vehicles", vehicles));
        final Map<String, Vehicle> held = beans.getBean(Garage.class).vehicles;
        final Engine original = held.get("first").engine;
        final Engine other = held.get("other").engine;

        final Engine electric = install(A, "electric", Electric.class);
        assertSame(electric, held.get("first").engine);
        assertSame(electric, held.get("second").engine);
        assertSame(electric, beans.getBean("car", Vehicle.class).engine, "a new instance");
        assertSame(other, held.get("other").engine, "the same class with another engine");

        replacements.unload(A);
        assertSame(original, held.get("first").engine);
        assertSame(original, held.get("second").engine);
        assertSame(other, held.get("other").engine);
    }

    @Test
    @DisplayName("an extension can define its bean again while another one replaces it")
    void definedAgain() {
        beans.registerBeanDefinition("own", define(Petrol.class).getBeanDefinition());
        start("car", define(Car.class).addPropertyReference("engine", "own"));
        beans.registerBeanDefinition("electric", define(Electric.class).getBeanDefinition());
        replacements.replace(beans, "electric", "own", B);
        final Engine electric = car().engine;

        replacements.startLoading(A);
        replacements.giveBack(beans, "own", A);
        beans.registerBeanDefinition("own", define(Turbo.class).getBeanDefinition());
        assertInstanceOf(Turbo.class, beans.getBean("own"), "the new bean and not the one of the other extension");
        replacements.finishLoading(A, true);
        beans.registerBeanDefinition("car", define(Car.class).addPropertyReference("engine", "own").getBeanDefinition());
        assertInstanceOf(Turbo.class, car().engine);

        replacements.replace(beans, "electric", "own", B);
        assertSame(electric, car().engine);
        replacements.unload(B);
        assertInstanceOf(Turbo.class, car().engine);
    }

    @Test
    @DisplayName("the other extension gets the name back if the bean can't be defined again")
    void notDefinedAgain() {
        beans.registerBeanDefinition("own", define(Petrol.class).getBeanDefinition());
        start("car", define(Car.class).addPropertyReference("engine", "own"));
        beans.registerBeanDefinition("electric", define(Electric.class).getBeanDefinition());
        replacements.replace(beans, "electric", "own", B);
        final Engine electric = car().engine;

        replacements.startLoading(A);
        replacements.giveBack(beans, "own", A);
        assertInstanceOf(Petrol.class, car().engine);
        replacements.finishLoading(A, false);

        assertSame(electric, car().engine);
        assertSame(electric, beans.getBean("own"));
    }

    @Test
    @DisplayName("restores the bean in use if no extension is given")
    void restoreInUse() {
        start("car", define(Car.class).addPropertyReference("engine", "engine"));
        final List<Engine> engines = new ArrayList<>(List.of(car().engine));
        engines.add(install(A, "electric", Electric.class));
        install(B, "petrol", Petrol.class);

        replacements.restore(beans, "engine");
        assertSame(engines.get(1), car().engine);
        replacements.restore(beans, "engine");
        assertSame(engines.get(0), car().engine);
        replacements.restore(beans, "engine");
        assertSame(engines.get(0), car().engine);
    }
}
