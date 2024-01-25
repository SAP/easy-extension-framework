package com.sap.cx.boosters.easy.core.spring.beans.dsl

import org.springframework.beans.factory.config.RuntimeBeanReference

interface GroovyBeanDefinitionWrapperDSL {

    void setParent(String parentName)

    void setParent(RuntimeBeanReference parentRef)

    void setInitMethod(String initMethod)

    void setAutowire(boolean autowire)

    void setAutowire(int autowire)

    void setConstructorArgs(List constructorArgs)

}
