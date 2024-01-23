/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.ast;

import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.core.Registry;
import groovy.lang.GroovyClassLoader;
import groovy.transform.CompilationUnitAware;
import org.codehaus.groovy.ast.ASTNode;
import org.codehaus.groovy.ast.AnnotationNode;
import org.codehaus.groovy.ast.ClassNode;
import org.codehaus.groovy.control.CompilationUnit;
import org.codehaus.groovy.control.CompilePhase;
import org.codehaus.groovy.control.SourceUnit;
import org.codehaus.groovy.transform.ASTTransformation;
import org.codehaus.groovy.transform.GroovyASTTransformation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// REVIEWME: this you might want to apply locally to the ScriptEngine
@GroovyASTTransformation(phase = CompilePhase.SEMANTIC_ANALYSIS)
public class ModelRegistryASTTransformationJ implements ASTTransformation, CompilationUnitAware {

    // REVIEWME: not sure log4j is enabled during standalone compilation
    private static final Logger LOG = LoggerFactory.getLogger(ModelRegistryASTTransformationJ.class);

    static final String CSN = ModelRegistryASTTransformationJ.class.getSimpleName();

    private CompilationUnit compilationUnit;

    private EasyTypesRegistry easyTypesRegistry;

    public ModelRegistryASTTransformationJ() {
        if (Registry.isCurrentTenantStarted()) {
            System.out.printf("initialization of %s [RUNTIME COMPILATION]%n", CSN);
            this.easyTypesRegistry = (EasyTypesRegistry)Registry.getCoreApplicationContext().getBean("easyTypesRegistry");
        } else {
            System.out.printf("initialization of %s [STANDALONE COMPILATION]%n", CSN);
            LOG.debug("no tenant started, ast transformation for {} are switched off", ModelASTTransformationJ.class.getName());
        }
    }

    @Override
    public void visit(ASTNode[] astNodes, SourceUnit sourceUnit) {

        if (easyTypesRegistry == null) return;

        // reference to the classloader
        final GroovyClassLoader classLoader = compilationUnit != null ? compilationUnit.getTransformLoader() : sourceUnit.getClassLoader();
        LOG.debug("nodes: {}, source: {}, classLoader: {}",astNodes, sourceUnit, classLoader);
        System.out.printf("%s nodes: %s, source: %s, classLoader: %s%n", ModelASTTransformationJ.class.getSimpleName(), astNodes, sourceUnit, classLoader);

        var annotationNode = (AnnotationNode)astNodes[0];
        var classNode = (ClassNode)astNodes[1];

        LOG.debug("classNode: {}, annotationNode: {}",classNode, annotationNode);
        System.out.printf("%s classNode: %s annotationNode: %s%n", CSN, classNode, annotationNode);

        var code = getAnnotation(annotationNode,"code");

        // TODO you might also want to check the class extends ItemModel
        if (code != null) {
            easyTypesRegistry.registerGroovyModelClass(code, classNode.getName());
        }

    }

    protected String getAnnotation(AnnotationNode annotation, String attribute) {
        var expression = annotation.getMember(attribute);
        return expression != null ? expression.getText() : null;
    }

    @Override
    public void setCompilationUnit(CompilationUnit unit) {
        this.compilationUnit = unit;
    }

}
