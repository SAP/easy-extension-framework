package com.sap.cx.boosters.easy.core.spring.beans.dsl

import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import com.sap.cx.boosters.easy.core.spring.beans.reader.impl.EasyBeanDefinitionReader
import de.hybris.platform.servicelayer.config.ConfigurationService
import groovy.transform.stc.ClosureParams
import groovy.transform.stc.SimpleType
import org.apache.commons.lang3.StringUtils
import org.springframework.beans.factory.config.ConfigurableBeanFactory
import org.springframework.beans.factory.config.RuntimeBeanReference
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionWrapper
import org.springframework.beans.factory.support.AbstractBeanDefinition
import org.springframework.beans.factory.support.BeanDefinitionRegistry
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.context.ConfigurableApplicationContext

class BeanDefinitionReaderDSL {

    int byName = AbstractBeanDefinition.AUTOWIRE_BY_NAME

    int byType = AbstractBeanDefinition.AUTOWIRE_BY_TYPE

    int constructor = AbstractBeanDefinition.AUTOWIRE_CONSTRUCTOR

    GroovyBeanDefinitionReader reader

    ConfigurableApplicationContext context

    ConfigurableBeanFactory beanFactory

    BeanDefinitionRegistry registry

    boolean webContext

    BeanDefinitionReaderDSL(ConfigurableApplicationContext context, boolean webContext = false) {
        this.context = context
        this.beanFactory = context.beanFactory
        this.reader = new EasyBeanDefinitionReader(
                context.getBeanFactory() as DefaultListableBeanFactory,
                context.getBean('loadBeansService') as LoadBeansService
        )
        this.registry = reader.registry
        this.webContext = webContext
    }

    GroovyBeanDefinitionReader beans(Closure<?> closure) {
        return reader.invokeBeanDefiningClosure(closure)
    }

    RuntimeBeanReference ref(String beanName) {
        reader.invokeMethod('ref', [beanName] as Object[]) as RuntimeBeanReference
    }

    // new bean definitions
    // GroovyBeanDefinitionWrapper bean(String name, Class beanClass, @ClosureParams(value = SimpleType, options = 'com.sap.cx.easy.dsl.GroovyBeanDefinitionWrapperDSL') Closure beanDefinition = null) {
    //     bean(name,beanClass,beanDefinition)
    // }

    // GroovyBeanDefinitionWrapper bean(String name, String beanClassName, @ClosureParams(value = SimpleType, options = 'com.sap.cx.easy.dsl.GroovyBeanDefinitionWrapperDSL') Closure beanDefinition = null) {
    //     bean(name,beanClassName,beanDefinition)
    // }

    // GroovyBeanDefinitionWrapper bean(String name, Class beanClass, Object constructorArg, @ClosureParams(value = SimpleType, options = 'com.sap.cx.easy.dsl.GroovyBeanDefinitionWrapperDSL') Closure beanDefinition = null) {
    //     bean(name,beanClass,[constructorArg],beanDefinition)
    // }

    // GroovyBeanDefinitionWrapper bean(String name, String beanClassName, Object constructorArg, @ClosureParams(value = SimpleType, options = 'com.sap.cx.easy.dsl.GroovyBeanDefinitionWrapperDSL') Closure beanDefinition = null) {
    //     bean(name,beanClassName,[constructorArg],beanDefinition)
    // }

    GroovyBeanDefinitionWrapper bean(String name, Class beanClass, @ClosureParams(value = SimpleType, options = 'com.sap.cx.boosters.easy.core.spring.beans.dsl.GroovyBeanDefinitionWrapperDSL') Closure beanDefinition = null) {
        List<Object> args = [beanClass]
        // if (constructorArgs) args.addAll(constructorArgs)
        if (beanDefinition) {
            args << beanDefinition
        }
        // reader.invokeBeanDefiningMethod(name,args.toArray())
        reader.invokeMethod('invokeBeanDefiningMethod', args.toArray())
    }

    GroovyBeanDefinitionWrapper bean(String name, String beanClassName, @ClosureParams(value = SimpleType, options = 'com.sap.cx.boosters.easy.core.spring.beans.dsl.GroovyBeanDefinitionWrapperDSL') Closure beanDefinition = null) {
        def beanClass = reader.resourceLoader.classLoader.loadClass(beanClassName)
        List<Object> args = [beanClass]
        // if (constructorArgs) args.addAll(constructorArgs)
        if (beanDefinition) {
            args << beanDefinition
        }
        // reader.invokeBeanDefiningMethod(name,args.toArray())
        reader.invokeMethod('invokeBeanDefiningMethod', args.toArray())
    }

    // org.springframework.core.AliasRegistry

    void registerAlias(String name, String alias) {
        def extensionId = currentExtensionId
        (reader as EasyBeanDefinitionReader).setExtensionId(extensionId)
        reader.registerAlias(name, alias)

        def configurationService = context.getBean('configurationService') as ConfigurationService
        def includedWebContextsForExtensionString = configurationService.getConfiguration().getString("easy.core.beans.inject.${extensionId}.applicationcontext.include.list", configurationService.getConfiguration().getString('easy.core.beans.inject.default.applicationcontext.include.list'))
        def defaultWebContexts = (configurationService.getConfiguration().getString('easy.core.beans.inject.default.applicationcontext.include.list') ?: '').split(',')*.trim()
        if (StringUtils.isNotEmpty(includedWebContextsForExtensionString)) {
            def includedWebContextsForExtensions = includedWebContextsForExtensionString.split(',')
            includedWebContextsForExtensions.each {
                def webAppCtx = loadBeansService.getWebApplicationContext(it) as ConfigurableApplicationContext
                // The definitions run again for each default web context. Until then, its own bean is still the one of the last
                // installation, which has old classes.
                def comesLater = null != webAppCtx && !webAppCtx.is(context) && defaultWebContexts.contains(it.trim()) && webAppCtx.containsBeanDefinition(name)
                if (null != webAppCtx && !comesLater) {
                    def webBeanDefReader = new EasyBeanDefinitionReader(
                            webAppCtx.getBeanFactory() as DefaultListableBeanFactory,
                            loadBeansService
                    )
                    webBeanDefReader.setExtensionId(extensionId)
                    webBeanDefReader.registerAlias(name, alias)
                }
            }
        }
    }

    /**
     * Adds a bean to a list, and removes it when the extension is uninstalled.
     *
     * @param position optional, <code>before: 'beanName'</code> or <code>after: 'beanName'</code>
     * @param target the name of a bean that is a list, or <code>beanName.property</code>
     * @param beanName the bean to add
     */
    void addToList(Map<String, String> position = [:], String target, String beanName) {
        def unknown = position.keySet() - ['before', 'after']
        if (unknown) {
            throw new IllegalArgumentException("addToList knows 'before' and 'after', but not ${unknown}")
        }
        loadBeansService.addToList(beanFactory as DefaultListableBeanFactory, target, beanName, position.before, position.after, currentExtensionId)
    }

    /**
     * Adds a bean to a map, and removes it when the extension is uninstalled.
     *
     * @param target the name of a bean that is a map, or <code>beanName.property</code>
     */
    void addToMap(String target, Object key, String beanName) {
        loadBeansService.addToMap(beanFactory as DefaultListableBeanFactory, target, key, beanName, currentExtensionId)
    }

    /**
     * Adds a populator to a converter, and removes it when the extension is uninstalled.
     */
    void addPopulator(Map<String, String> position = [:], String converter, String populator) {
        addToList(position, "${converter}.populators".toString(), populator)
    }

    private LoadBeansService getLoadBeansService() {
        (reader as EasyBeanDefinitionReader).loadBeansService
    }

    private String getCurrentExtensionId() {
        context.getBean('sessionService').getAttribute('extensionId') as String
    }

    void removeAlias(String alias) {
        reader.registry.removeAlias(alias)
    }

    boolean isAlias(String name) {
        reader.registry.isAlias(name)
    }

    String[] getAliases(String name) {
        reader.registry.getAliases(name)
    }

    def propertyMissing(String name) {
        if (context.containsBean(name)) {
            context.getBean(name)
        } else {
            reader.getMetaClass().getProperty(reader, name)
        }
    }

    def methodMissing(String name, def args) {
        // Another extension can have replaced this bean, but its replacement does not fit to the new one
        loadBeansService.prepareDefinition(beanFactory as DefaultListableBeanFactory, name,
                context.containsBean('sessionService') ? currentExtensionId : null)
        def result = reader.invokeMethod(name, args)
        // At once and not at the end, because addToList() or a getBean() may create the bean on the next line
        (reader as EasyBeanDefinitionReader).applyListsAndMaps()
        return result
    }

}
