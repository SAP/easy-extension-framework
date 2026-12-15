package com.sap.cx.boosters.easy.core.spring.beans

import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory

interface EasyBeanDefinitionReaderFactory {

    GroovyBeanDefinitionReader createReader(DefaultListableBeanFactory beanFactory)

}
