package com.sap.cx.boosters.easy.core.registry.impl;

import com.sap.cx.boosters.easy.core.annotations.Model;
import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import de.hybris.platform.core.Registry;
import groovy.lang.GroovyClassLoader;
import javassist.ClassPool;
import javassist.LoaderClassPath;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.customizers.ASTTransformationCustomizer;
import org.codehaus.groovy.control.customizers.ImportCustomizer;

import jakarta.annotation.PostConstruct;

public class DefaultEasyClassesRegistry implements EasyClassesRegistry {

    public static final String DSL_STATIC_IMPORT = "com.sap.cx.boosters.easy.core.spring.beans.dsl.EasyBeanDefinitionReadersDSL";

    private GroovyClassLoader classLoader;

    private ClassPool classPool;

    @Override
    public GroovyClassLoader getGroovyClassLoader() {
        return classLoader;
    }

    @Override
    public ClassPool getClassPool() {
        return classPool;
    }

    @PostConstruct
    public void init() {

        final CompilerConfiguration compilerConfig = new CompilerConfiguration();
        final var importCustomizer = new ImportCustomizer();
        importCustomizer.addStaticStars(DSL_STATIC_IMPORT);
        compilerConfig.addCompilationCustomizers(importCustomizer);
        compilerConfig.addCompilationCustomizers(new ASTTransformationCustomizer(Model.class));
        final EasyGroovyClassLoader groovyClassLoader = new EasyGroovyClassLoader(Registry.class.getClassLoader(), compilerConfig);
        this.classLoader = groovyClassLoader;

        // REVIEWME see the note on memory usage of ClassPool

        this.classPool = new ClassPool();
        this.classPool.insertClassPath(new LoaderClassPath(groovyClassLoader));

    }

}
