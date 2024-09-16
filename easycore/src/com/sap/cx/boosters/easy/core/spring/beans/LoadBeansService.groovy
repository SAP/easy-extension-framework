package com.sap.cx.boosters.easy.core.spring.beans


import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.web.context.WebApplicationContext

interface LoadBeansService {

    void registerDependentBeansProperties(DefaultListableBeanFactory beanFactory, String alias)

    void clearDependentBeansPropertiesCache(DefaultListableBeanFactory beanFactory, String beanName)

    void backupBeanValue(DefaultListableBeanFactory beanFactory, String beanName)

    void restoreBeanValue(DefaultListableBeanFactory beanFactory, String alias)

    void injectBeanToDependentBeansProperty(DefaultListableBeanFactory beanFactory, String alias)

    void injectBeanToDependentBeansProperty(DefaultListableBeanFactory beanFactory, String alias, Object bean)

    Map<ClassLoader, WebApplicationContext> getWebApplicationContexts()

    WebApplicationContext getWebApplicationContext(String name)

    Map<String, WebApplicationContext> getSpringWebContexts()

}
