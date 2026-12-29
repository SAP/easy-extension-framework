package com.sap.cx.boosters.easy.core.spring.beans.reader.impl

import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import org.codehaus.groovy.runtime.DefaultGroovyMethods
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory

class EasyBeanDefinitionReader extends GroovyBeanDefinitionReader {

    final LoadBeansService loadBeansService

    EasyBeanDefinitionReader(DefaultListableBeanFactory registry, LoadBeansService loadBeansService) {
        super(registry)
        this.loadBeansService = loadBeansService
    }

    @Override
    Object invokeMethod(String name, Object arg) {

        // Groovy passes an array, but callers from code may pass a single value
        def args = arg instanceof Object[] ? (Object[]) arg : [arg] as Object[]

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

            return result

        }

        return super.invokeMethod(name, args)

    }
}
