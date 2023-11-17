package com.sap.cx.boosters.easy.core.spring.beans.reader.impl

import com.sap.cx.boosters.easy.core.exception.EasyCoreException
import com.sap.cx.boosters.easy.core.spring.WebApplicationContextsUtil
import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import com.sap.cx.boosters.easy.core.spring.beans.reader.EasyBeanDefinitionReaderService
import com.sap.cx.boosters.easy.core.spring.beans.reader.impl.EasyBeanDefinitionReader
import de.hybris.platform.core.Registry
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.context.ApplicationContext
import org.springframework.context.ConfigurableApplicationContext

/**
 * Just a wrapper for easyBeanDefinitionReaderService to expose static metods to be used for the DSL
 */
class DSLEasyBeanDefinitionReaders {

    private static EasyBeanDefinitionReaderService easyBeanDefinitionReaderService = Registry.getCoreApplicationContext().getBean('easyBeanDefinitionReaderService')

    /**
     * Reads beans definition to add to spring core context
     *
     * @param closure
     */
    static void easyCoreBeans(@DelegatesTo(DefaultListableBeanFactory.class) Closure closure) {
        easyBeanDefinitionReaderService.coreBeanDefinitionReader.beans(closure)
    }

    /**
     * Reads beans definition to add to spring web context
     *
     * @param closure
     */
    static void easyWebBeans(String context, @DelegatesTo(DefaultListableBeanFactory.class) Closure closure) throws EasyCoreException {
        def webContexts = easyBeanDefinitionReaderService.webBeanDefinitionReaderMap
        if (webContexts.containsKey(context)) {
            webContexts.get(context).beans(closure)
        } else {
            throw new EasyCoreException("Invalid web context ${context}")
        }
    }

}
