package com.sap.cx.boosters.easy.core.registry.impl;

import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import de.hybris.platform.core.Registry;
import groovy.lang.GroovyClassLoader;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.customizers.ImportCustomizer;

import javax.annotation.PostConstruct;

public class DefaultEasyClassesRegistry implements EasyClassesRegistry {

    public static final String DSL_STATIC_IMPORT = "com.sap.cx.boosters.easy.core.spring.beans.reader.impl.DSLEasyBeanDefinitionReaders";

    private GroovyClassLoader classLoader;

    @Override
    public GroovyClassLoader getGroovyClassLoader() {
        return classLoader;
    }

    @PostConstruct
    public void init() {
        final CompilerConfiguration compilerConfig = new CompilerConfiguration();
        var importCustomizer = new ImportCustomizer();
        importCustomizer.addStaticStars(DSL_STATIC_IMPORT);
        compilerConfig.addCompilationCustomizers(importCustomizer);
        this.classLoader = new GroovyClassLoader(Registry.class.getClassLoader(), compilerConfig);
    }
}
