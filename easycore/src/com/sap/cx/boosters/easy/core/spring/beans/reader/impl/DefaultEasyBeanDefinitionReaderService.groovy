package com.sap.cx.boosters.easy.core.spring.beans.reader.impl

import com.sap.cx.boosters.easy.core.spring.WebApplicationContextsUtil
import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import com.sap.cx.boosters.easy.core.spring.beans.reader.EasyBeanDefinitionReaderService
import de.hybris.platform.core.Registry
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.context.ApplicationContext
import org.springframework.context.ConfigurableApplicationContext

class DefaultEasyBeanDefinitionReaderService implements EasyBeanDefinitionReaderService {

    LoadBeansService loadBeansService

    Map<String,GroovyBeanDefinitionReader> easyWebBeanDefinitionReaderMap

    @Override
    GroovyBeanDefinitionReader getCoreBeanDefinitionReader() {
        buildBeanDefinitionReader(Registry.applicationContext)
    }

    @Override
    Map<String,GroovyBeanDefinitionReader> getWebBeanDefinitionReaderMap() {
        def springRootWebContexts = WebApplicationContextsUtil.getContexts()
        // springRootWebContexts.each {cl,ctx ->
        //     ctx.servletContext.attributeNames.each{
        //         println it
        //     }
        // }
        springRootWebContexts.collectEntries {[(it.value.applicationName):buildBeanDefinitionReader(it.value)]}
    }

    private GroovyBeanDefinitionReader buildBeanDefinitionReader(ApplicationContext context) {
        new EasyBeanDefinitionReader((DefaultListableBeanFactory) ((ConfigurableApplicationContext)context).getBeanFactory(),loadBeansService)
    }

}
