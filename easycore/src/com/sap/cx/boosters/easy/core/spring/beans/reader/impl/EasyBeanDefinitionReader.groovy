package com.sap.cx.boosters.easy.core.spring.beans.reader.impl

import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import org.codehaus.groovy.runtime.DefaultGroovyMethods
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.context.ConfigurableApplicationContext

class EasyBeanDefinitionReader extends GroovyBeanDefinitionReader {

    final LoadBeansService loadBeansService

    boolean injectDependenciesIntoWebContexts = false

    EasyBeanDefinitionReader(DefaultListableBeanFactory registry, LoadBeansService loadBeansService) {
        super(registry)
        this.loadBeansService = loadBeansService
    }

    @Override
    Object invokeMethod(String name, Object arg) {

        def args = (Object[]) ((Object[]) arg)

        if ('registerAlias' == name) {
            MetaClass mc = DefaultGroovyMethods.getMetaClass(this.getRegistry())
            if (mc.respondsTo(this.registry, name, args).isEmpty()) {
                return this
            }
            def alias = args[1] as String
            def beanFactory = this.registry as DefaultListableBeanFactory
            loadBeansService.registerDependentBeansProperties(beanFactory, alias)
            loadBeansService.backupBeanValue(beanFactory, alias)

            def result = mc.invokeMethod(this.registry, name, args)

            loadBeansService.injectBeanToDependentBeansProperty(beanFactory, alias)

            if (injectDependenciesIntoWebContexts) {

                loadBeansService.springWebContexts.values().each { context ->
                    if (context instanceof ConfigurableApplicationContext) {
                        loadBeansService.injectBeanToDependentBeansProperty(context.beanFactory, alias)
                    }
                }

            }

            return result

        }

        return super.invokeMethod(name, arg)

    }
}
