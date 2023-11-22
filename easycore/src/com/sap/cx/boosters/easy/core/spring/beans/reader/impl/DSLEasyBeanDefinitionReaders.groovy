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

    private static final LoadBeansService LOADBEANSSERVICE = Registry.getCoreApplicationContext().getBean('loadBeansService')

    /**
     * Reads beans definition to add to spring core context
     *
     * @param closure the closure
     */
    static void easyCoreBeans(@DelegatesTo(DefaultListableBeanFactory) Closure closure) {
        buildBeanDefinitionReader((ConfigurableApplicationContext) Registry.applicationContext).beans(closure)
    }

    /**
     * Reads beans definition to add to spring web context
     *
     * @param closure the closure
     */
    static void easyWebBeans(String context, @DelegatesTo(DefaultListableBeanFactory) Closure closure) throws EasyCoreException {
        buildBeanDefinitionReader((ConfigurableApplicationContext) LOADBEANSSERVICE.getWebApplicationContext(context)).beans(closure)
    }

    static private GroovyBeanDefinitionReader buildBeanDefinitionReader(ConfigurableApplicationContext context) {
        new EasyBeanDefinitionReader((DefaultListableBeanFactory) context.getBeanFactory(), LOADBEANSSERVICE)
    }

}
