package com.sap.cx.boosters.easy.core.spring.beans.dsl

import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import com.sap.cx.boosters.easy.core.spring.beans.reader.impl.EasyBeanDefinitionReader
import de.hybris.platform.core.Registry
import de.hybris.platform.servicelayer.config.ConfigurationService
import de.hybris.platform.servicelayer.session.SessionService
import de.hybris.platform.util.Config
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

    SessionService sessionService

    ConfigurationService configurationService

    boolean webContext

    BeanDefinitionReaderDSL(ConfigurableApplicationContext context, boolean webContext=false) {
        this.context = context
        this.beanFactory = context.beanFactory
        this.reader = new EasyBeanDefinitionReader(
                context.getBeanFactory() as DefaultListableBeanFactory,
                context.getBean('loadBeansService') as LoadBeansService
        )
        this.sessionService = context.getBean('sessionService') as SessionService
        this.configurationService = context.getBean('configurationService') as ConfigurationService
        this.registry = reader.registry
        this.webContext = webContext
    }

    GroovyBeanDefinitionReader beans(Closure<?> closure) {
        return reader.invokeBeanDefiningClosure(closure)
    }

    RuntimeBeanReference ref(String beanName) {
        reader.invokeMethod('ref', beanName)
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
        reader.registerAlias(name, alias)

        def extensionId = sessionService.getAttribute('extensionId')
        def includedWebContextsForExtensionString = configurationService.getConfiguration().getString("easy.core.beans.inject.${extensionId}.applicationcontext.include.list", configurationService.getConfiguration().getString('easy.core.beans.inject.default.applicationcontext.include.list'))
        if(StringUtils.isNotEmpty(includedWebContextsForExtensionString)){
            def includedWebContextsForExtensions = includedWebContextsForExtensionString.split(',')
            def loadBeansService = ((EasyBeanDefinitionReader)reader).loadBeansService
            includedWebContextsForExtensions.each {
                def webAppCtx = loadBeansService.getWebApplicationContext(it) as ConfigurableApplicationContext
                def webBeanDefReader = new EasyBeanDefinitionReader(
                        webAppCtx.getBeanFactory() as DefaultListableBeanFactory,
                        loadBeansService
                )
                webBeanDefReader.registerAlias(name, alias)
            }
        }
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
        return reader.invokeMethod(name, args)
    }

}
