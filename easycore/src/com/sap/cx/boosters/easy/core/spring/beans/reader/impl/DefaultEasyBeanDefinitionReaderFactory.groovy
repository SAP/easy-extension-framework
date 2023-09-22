package com.sap.cx.boosters.easy.core.spring.beans.reader.impl

import com.sap.cx.boosters.easy.core.spring.beans.EasyBeanDefinitionReaderFactory
import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory

class DefaultEasyBeanDefinitionReaderFactory implements EasyBeanDefinitionReaderFactory {

    LoadBeansService loadBeansService

    @Override
    GroovyBeanDefinitionReader createReader(DefaultListableBeanFactory beanFactory) {
        return new EasyBeanDefinitionReader(beanFactory, loadBeansService)
    }

    void setLoadBeansService(LoadBeansService loadBeansService) {
        this.loadBeansService = loadBeansService
    }
}
