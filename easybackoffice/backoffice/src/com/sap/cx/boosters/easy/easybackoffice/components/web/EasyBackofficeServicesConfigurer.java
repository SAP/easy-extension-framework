/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.backoffice.config.impl.BackofficeWidgetPersistenceService;
import com.hybris.cockpitng.engine.impl.DefaultSessionWidgetInstanceRegistry;
import com.hybris.cockpitng.modules.core.impl.CockpitModuleComponentDefinitionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.beans.factory.config.RuntimeBeanReference;

import java.util.Map;

/**
 * Replaces the classes of three services of the Backoffice by the ones that know easy extensions. All their other settings stay as they are, also those that a
 * project has changed. A service that a project has replaced by its own class stays as well. Then only widgets in easy extensions are not possible.
 */
public class EasyBackofficeServicesConfigurer implements BeanFactoryPostProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyBackofficeServicesConfigurer.class);

    private static final String COMPONENTS = "easyBackofficeComponents";

    private static final String VIEW_HELPER = "cockpitUIFactoryBeanAccesHelper";

    private static final String VIEW_LOADER = "easyComponentsViewLoader";

    private static final String VIEW_LOADER_PROPERTY = "cockpitResourceLoader";

    private static final Map<String, Replacement> REPLACEMENTS = Map.of(
            "moduleComponentDefinitionService", new Replacement(CockpitModuleComponentDefinitionService.class, EasyComponentDefinitionService.class),
            "widgetPersistenceService", new Replacement(BackofficeWidgetPersistenceService.class, EasyWidgetPersistenceService.class),
            "sessionWidgetInstanceRegistry", new Replacement(DefaultSessionWidgetInstanceRegistry.class, EasySessionWidgetInstanceRegistry.class));

    @Override
    public void postProcessBeanFactory(final ConfigurableListableBeanFactory beanFactory) {
        REPLACEMENTS.forEach((name, replacement) -> {
            final BeanDefinition definition = find(beanFactory, name);
            if (definition != null && replacement.original().getName().equals(beanFactory.getMergedBeanDefinition(realName(beanFactory, name)).getBeanClassName())) {
                definition.setBeanClassName(replacement.extended().getName());
                definition.getPropertyValues().add(COMPONENTS, new RuntimeBeanReference(COMPONENTS));
            } else {
                LOG.warn("The bean '{}' of the Backoffice isn't a {}. Easy extensions can't add widgets.", name, replacement.original().getName());
            }
        });
        final BeanDefinition helper = find(beanFactory, VIEW_HELPER);
        final BeanDefinition loader = find(beanFactory, VIEW_LOADER);
        if (helper != null && loader != null) {
            final Object original = beanFactory.getMergedBeanDefinition(realName(beanFactory, VIEW_HELPER)).getPropertyValues().get(VIEW_LOADER_PROPERTY);
            if (original != null) {
                loader.getPropertyValues().add("delegate", original);
            }
            helper.getPropertyValues().add(VIEW_LOADER_PROPERTY, new RuntimeBeanReference(VIEW_LOADER));
        }
    }

    private static BeanDefinition find(final ConfigurableListableBeanFactory beanFactory, final String name) {
        final String realName = realName(beanFactory, name);
        return beanFactory.containsBeanDefinition(realName) ? beanFactory.getBeanDefinition(realName) : null;
    }

    /** The name of the definition behind an alias */
    private static String realName(final ConfigurableListableBeanFactory beanFactory, final String name) {
        if (beanFactory.containsBeanDefinition(name)) {
            return name;
        }
        for (final String other : beanFactory.getAliases(name)) {
            if (beanFactory.containsBeanDefinition(other)) {
                return other;
            }
        }
        return name;
    }

    private record Replacement(Class<?> original, Class<?> extended) {
    }

}
