package com.sap.cx.boosters.easy.core.spring.beans.reader.impl

import com.sap.cx.boosters.easy.core.exception.EasyCoreException
import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import de.hybris.platform.core.Registry
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.context.ConfigurableApplicationContext
/**
 * Just a wrapper for easyBeanDefinitionReaderService to expose static metods to be used for the DSL
 */
class DSLEasyBeanDefinitionReaders {

    private static LoadBeansService loadBeansService = Registry.getCoreApplicationContext().getBean('loadBeansService')

    /**
     * Reads beans definition to add to spring core context
     *
     * @param closure
     */
    static void easyCoreBeans(@DelegatesTo(DefaultListableBeanFactory.class) Closure closure) {
        buildBeanDefinitionReader((ConfigurableApplicationContext)Registry.applicationContext).beans(closure)
    }

    /**
     * Reads beans definition to add to spring web context
     *
     * @param closure
     */
    static void easyWebBeans(String context, @DelegatesTo(DefaultListableBeanFactory.class) Closure closure) throws EasyCoreException {
        buildBeanDefinitionReader((ConfigurableApplicationContext)loadBeansService.getWebApplicationContext(context)).beans(closure)
    }

    static private GroovyBeanDefinitionReader buildBeanDefinitionReader(ConfigurableApplicationContext context) {
        new EasyBeanDefinitionReader((DefaultListableBeanFactory)context.getBeanFactory(),loadBeansService)
    }

}
