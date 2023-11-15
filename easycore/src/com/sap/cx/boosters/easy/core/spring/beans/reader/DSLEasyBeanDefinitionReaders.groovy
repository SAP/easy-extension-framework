package com.sap.cx.boosters.easy.core.spring.beans.reader

import com.sap.cx.boosters.easy.core.exception.EasyCoreException
import com.sap.cx.boosters.easy.core.spring.WebApplicationContextsUtil
import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import com.sap.cx.boosters.easy.core.spring.beans.reader.impl.EasyBeanDefinitionReader
import de.hybris.platform.core.Registry
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.context.ApplicationContext
import org.springframework.context.ConfigurableApplicationContext

class DSLEasyBeanDefinitionReaders {

    private static GroovyBeanDefinitionReader EASY_CORE_BEAN_FACTORY = buildBeanDefinitionReader(Registry.applicationContext)

    private static Map<String,GroovyBeanDefinitionReader> WEB_CORE_BEAN_FACTORY_MAP = WebApplicationContextsUtil.getContexts()
            .collectEntries {[(it.value.applicationName):buildBeanDefinitionReader(it.value)]}


    private static GroovyBeanDefinitionReader buildBeanDefinitionReader(ApplicationContext context) {
        final LoadBeansService loadBeansService = (LoadBeansService)Registry.getCoreApplicationContext().getBean('loadBeansService')
        return new EasyBeanDefinitionReader((DefaultListableBeanFactory) ((ConfigurableApplicationContext)context).getBeanFactory(),loadBeansService)
    }

    /**
     * Reads beans definition to add to spring core context
     *
     * @param closure
     */
    static void easyCoreBeans(@DelegatesTo(DefaultListableBeanFactory.class) Closure closure) {
        EASY_CORE_BEAN_FACTORY.beans(closure)
    }

    /**
     * Reads beans definition to add to spring web context
     *
     * @param closure
     */
    static void easyWebBeans(String context, @DelegatesTo(DefaultListableBeanFactory.class) Closure closure) throws EasyCoreException {
        if (WEB_CORE_BEAN_FACTORY_MAP.containsKey(context)) {
            WEB_CORE_BEAN_FACTORY_MAP.get(context).beans(closure)
        } else {
            throw new EasyCoreException("Invalid web context ${context}")
        }
    }

}
