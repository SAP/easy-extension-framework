package com.sap.cx.boosters.easy.core.spring.beans.dsl

import com.sap.cx.boosters.easy.core.exception.EasyCoreException
import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import de.hybris.platform.core.Registry
import de.hybris.platform.util.Config
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.ConfigurableApplicationContext

/**
 * Just a wrapper for easyBeanDefinitionReaderService to expose static metods to be used for the DSL
 */
class EasyBeanDefinitionReadersDSL {

    private static final Logger LOG = LoggerFactory.getLogger(EasyBeanDefinitionReadersDSL)

    /**
     * Reads beans definition to add to spring global context
     *
     * @param closure the closure
     */
    static void easyGlobalBeans(@DelegatesTo(BeanDefinitionReaderDSL) Closure closure) {
        def context = Registry.singletonGlobalApplicationContext as ConfigurableApplicationContext
        def bdrWrapper = new BeanDefinitionReaderDSL(context, false)
        closure.delegate = bdrWrapper
        closure.resolveStrategy = Closure.DELEGATE_FIRST
        closure.call()
        bdrWrapper.reader.finalizeDeferredProperties()

        // Registering global beans to core context
        easyCoreBeans {closure}

        // Register the core beans to configured web contexts
        def configuredContextsString = Config.getParameter('easy.core.beans.inject.default.applicationcontext.include.list')
        def configuredContexts = configuredContextsString.split(',').collect { it.trim() }.findAll { it }
        configuredContexts.each {
            easyWebBeans(it, closure)
        }
    }

    /**
     * Reads beans definition to add to spring core context
     *
     * @param closure the closure
     */
    static void easyCoreBeans(@DelegatesTo(BeanDefinitionReaderDSL) Closure closure) {
        def bdrWrapper = new BeanDefinitionReaderDSL(Registry.applicationContext as ConfigurableApplicationContext, false)
        closure.delegate = bdrWrapper
        closure.resolveStrategy = Closure.DELEGATE_FIRST
        closure.call()
        bdrWrapper.reader.finalizeDeferredProperties()

        // Register the core beans to configured web contexts
        def configuredContextsString = Config.getParameter('easy.core.beans.inject.default.applicationcontext.include.list')
        def configuredContexts = configuredContextsString.split(',').collect { it.trim() }.findAll { it }
        configuredContexts.each {
            easyWebBeans(it, closure)
        }
    }

    /**
     * Reads beans definition to add to spring web context
     *
     * @param closure the closure
     */
    static void easyWebBeans(String context, @DelegatesTo(BeanDefinitionReaderDSL) Closure closure) throws EasyCoreException {
        def loadBeansService = Registry.coreApplicationContext.getBean('loadBeansService') as LoadBeansService
        def webContext = loadBeansService.getWebApplicationContext(context)
        if (null != webContext) {
            def bdrWrapper = new BeanDefinitionReaderDSL(webContext as ConfigurableApplicationContext, true)
            closure.delegate = bdrWrapper
            closure.resolveStrategy = Closure.DELEGATE_FIRST
            closure.call()
            bdrWrapper.reader.finalizeDeferredProperties()
        } else {
            LOG.warn("Web context '{}' not found. Skipping...", context)
        }
    }

}
