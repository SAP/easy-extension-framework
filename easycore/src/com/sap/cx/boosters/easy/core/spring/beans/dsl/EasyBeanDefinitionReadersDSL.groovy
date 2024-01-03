package com.sap.cx.boosters.easy.core.spring.beans.dsl

import com.sap.cx.boosters.easy.core.exception.EasyCoreException
import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import de.hybris.platform.core.Registry
import org.springframework.context.ConfigurableApplicationContext

/**
 * Just a wrapper for easyBeanDefinitionReaderService to expose static metods to be used for the DSL
 */
class EasyBeanDefinitionReadersDSL {

    // private static final LoadBeansService LOADBEANSSERVICE = Registry.getCoreApplicationContext().getBean('loadBeansService')

    /**
     * Reads beans definition to add to spring core context
     *
     * @param closure the closure
     */
    static void easyCoreBeans(@DelegatesTo(BeanDefinitionReaderDSL) Closure closure) {
        def bdrWrapper = new BeanDefinitionReaderDSL(Registry.applicationContext as ConfigurableApplicationContext)
        closure.delegate = bdrWrapper
        closure.resolveStrategy = Closure.DELEGATE_FIRST
        closure.call()
        bdrWrapper.reader.finalizeDeferredProperties()
        // buildBeanDefinitionReader((ConfigurableApplicationContext) Registry.applicationContext).beans(closure)
    }

    /**
     * Reads beans definition to add to spring web context
     *
     * @param closure the closure
     */
    static void easyWebBeans(String context, @DelegatesTo(BeanDefinitionReaderDSL) Closure closure) throws EasyCoreException {
        def loadBeansService = Registry.coreApplicationContext.getBean('loadBeansService') as LoadBeansService
        def bdrWrapper = new BeanDefinitionReaderDSL(loadBeansService.getWebApplicationContext(context) as ConfigurableApplicationContext)
        closure.delegate = bdrWrapper
        closure.resolveStrategy = Closure.DELEGATE_FIRST
        closure.call()
        bdrWrapper.reader.finalizeDeferredProperties()
        // buildBeanDefinitionReader((ConfigurableApplicationContext) LOADBEANSSERVICE.getWebApplicationContext(context)).beans(closure)
    }

    // static private GroovyBeanDefinitionReader buildBeanDefinitionReader(ConfigurableApplicationContext context) {
    //     new EasyBeanDefinitionReader((DefaultListableBeanFactory) context.getBeanFactory(), LOADBEANSSERVICE)
    // }

}
