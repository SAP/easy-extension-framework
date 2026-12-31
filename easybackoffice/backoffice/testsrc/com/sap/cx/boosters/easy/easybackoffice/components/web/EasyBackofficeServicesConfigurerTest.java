/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.backoffice.config.impl.BackofficeCockpitConfigurationService;
import com.hybris.backoffice.config.impl.BackofficeWidgetPersistenceService;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.RuntimeBeanReference;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.beans.factory.support.RootBeanDefinition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Unit tests for {@link EasyBackofficeServicesConfigurer}.
 */
@UnitTest
@DisplayName("EasyBackofficeServicesConfigurer Unit Tests")
class EasyBackofficeServicesConfigurerTest {

    private final DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();

    @Test
    @DisplayName("replaces the class of a service and keeps its settings")
    void replacesClass() {
        final RootBeanDefinition service = new RootBeanDefinition(BackofficeWidgetPersistenceService.class.getName());
        service.getPropertyValues().add("setting", "of the project");
        beanFactory.registerBeanDefinition("defaultWidgetPersistenceService", service);
        beanFactory.registerAlias("defaultWidgetPersistenceService", "widgetPersistenceService");

        new EasyBackofficeServicesConfigurer().postProcessBeanFactory(beanFactory);

        assertEquals(EasyWidgetPersistenceService.class.getName(), service.getBeanClassName());
        assertEquals("of the project", service.getPropertyValues().get("setting"));
        assertEquals(new RuntimeBeanReference("easyBackofficeComponents"), service.getPropertyValues().get("easyBackofficeComponents"));
    }

    @Test
    @DisplayName("keeps a service that a project has replaced by its own class")
    void keepsForeignClass() {
        final RootBeanDefinition service = new RootBeanDefinition("org.example.ProjectPersistenceService");
        beanFactory.registerBeanDefinition("widgetPersistenceService", service);

        new EasyBackofficeServicesConfigurer().postProcessBeanFactory(beanFactory);

        assertEquals("org.example.ProjectPersistenceService", service.getBeanClassName());
        assertFalse(service.getPropertyValues().contains("easyBackofficeComponents"));
    }

    @Test
    @DisplayName("the service of the configurations is replaced too, but gets no components")
    void replacesConfigurationService() {
        final RootBeanDefinition service = new RootBeanDefinition(BackofficeCockpitConfigurationService.class.getName());
        beanFactory.registerBeanDefinition("cockpitConfigurationService", service);

        new EasyBackofficeServicesConfigurer().postProcessBeanFactory(beanFactory);

        assertEquals(EasyCockpitConfigurationService.class.getName(), service.getBeanClassName());
        assertFalse(service.getPropertyValues().contains("easyBackofficeComponents"));
    }

    @Test
    @DisplayName("the loader of the views keeps the one of the Backoffice for all other files")
    void replacesViewLoader() {
        final RootBeanDefinition helper = new RootBeanDefinition("org.example.Helper");
        helper.getPropertyValues().add("cockpitResourceLoader", new RuntimeBeanReference("original"));
        final RootBeanDefinition loader = new RootBeanDefinition(EasyComponentsResourceLoader.class.getName());
        beanFactory.registerBeanDefinition("cockpitUIFactoryBeanAccesHelper", helper);
        beanFactory.registerBeanDefinition("easyComponentsViewLoader", loader);

        new EasyBackofficeServicesConfigurer().postProcessBeanFactory(beanFactory);

        assertEquals(new RuntimeBeanReference("easyComponentsViewLoader"), helper.getPropertyValues().get("cockpitResourceLoader"));
        assertEquals(new RuntimeBeanReference("original"), loader.getPropertyValues().get("delegate"));
    }

}
