package com.sap.cx.boosters.easy.core.spring.beans

import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory

interface LoadBeansService {

    void registerDependentBeansProperties(DefaultListableBeanFactory beanFactory, String alias)

    void clearDependentBeansPropertiesCache(DefaultListableBeanFactory beanFactory, String beanName)

    void backupBeanValue(DefaultListableBeanFactory beanFactory, String beanName)

    void restoreBeanValue(DefaultListableBeanFactory beanFactory, String alias)

    void injectBeanToDependentBeansProperty(DefaultListableBeanFactory beanFactory, String alias)

    GroovyBeanDefinitionReader createReader(DefaultListableBeanFactory beanFactory)
}