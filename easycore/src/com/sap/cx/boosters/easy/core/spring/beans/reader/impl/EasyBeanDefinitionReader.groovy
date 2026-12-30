package com.sap.cx.boosters.easy.core.spring.beans.reader.impl

import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import org.codehaus.groovy.runtime.DefaultGroovyMethods
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory

class EasyBeanDefinitionReader extends GroovyBeanDefinitionReader {

    final LoadBeansService loadBeansService

    private String extensionId

    EasyBeanDefinitionReader(DefaultListableBeanFactory registry, LoadBeansService loadBeansService) {
        super(registry)
        this.loadBeansService = loadBeansService
    }

    /**
     * Call this method and do not set the property, which the superclass takes for a property of a bean.
     *
     * @param extensionId the extension that the beans belong to, its aliases are taken back when it is uninstalled
     */
    void setExtensionId(String extensionId) {
        this.@extensionId = extensionId
    }

    /**
     * Spring keeps lists and maps back until all beans are defined, and its method for this is private. Without this call they are
     * lost. An empty definition makes Spring set them.
     */
    void applyListsAndMaps() {
        invokeBeanDefiningClosure {}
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
            loadBeansService.replaceBean(this.registry as DefaultListableBeanFactory, args[0] as String, args[1] as String, this.@extensionId)

            return null

        }

        return super.invokeMethod(name, args)

    }
}
