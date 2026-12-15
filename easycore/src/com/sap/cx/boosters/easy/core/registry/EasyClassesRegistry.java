package com.sap.cx.boosters.easy.core.registry;

import groovy.lang.GroovyClassLoader;
import javassist.ClassPool;

public interface EasyClassesRegistry {

    GroovyClassLoader getGroovyClassLoader();

    ClassPool getClassPool();

}
