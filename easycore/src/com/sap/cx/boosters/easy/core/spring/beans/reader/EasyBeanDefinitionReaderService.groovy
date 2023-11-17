package com.sap.cx.boosters.easy.core.spring.beans.reader

import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader

interface EasyBeanDefinitionReaderService {

    GroovyBeanDefinitionReader getCoreBeanDefinitionReader()

    Map<String,GroovyBeanDefinitionReader> getWebBeanDefinitionReaderMap()

}