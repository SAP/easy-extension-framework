/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans;

import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.web.context.WebApplicationContext;

import java.util.Map;

public interface LoadBeansService extends ExtensionBeansHandler {

    void replaceBean(DefaultListableBeanFactory beanFactory, String beanName, String alias, String extensionId);

    /**
     * Called before an extension defines a bean. If the bean is already there and other extensions have replaced it, then they
     * give it back until they are loaded again.
     */
    void prepareDefinition(DefaultListableBeanFactory beanFactory, String beanName, String extensionId);

    void restoreBeanValue(DefaultListableBeanFactory beanFactory, String alias);

    void restoreBeanValue(DefaultListableBeanFactory beanFactory, String alias, String extensionId);

    void addToList(DefaultListableBeanFactory beanFactory, String target, String beanName, String before, String after, String extensionId);

    void addToMap(DefaultListableBeanFactory beanFactory, String target, Object key, String beanName, String extensionId);

    Map<ClassLoader, WebApplicationContext> getWebApplicationContexts();

    WebApplicationContext getWebApplicationContext(String name);

    Map<String, WebApplicationContext> getSpringWebContexts();

}
