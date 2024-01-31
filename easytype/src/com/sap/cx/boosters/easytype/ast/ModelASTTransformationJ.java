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
import org.codehaus.groovy.ast.ClassHelper;
import org.codehaus.groovy.ast.ClassNode;
import org.codehaus.groovy.control.CompilationUnit;
import org.codehaus.groovy.control.CompilePhase;
import org.codehaus.groovy.control.SourceUnit;
import org.codehaus.groovy.transform.ASTTransformation;
import org.codehaus.groovy.transform.GroovyASTTransformation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// REVIEWME: check what phase is best to apply the transformation
@GroovyASTTransformation(phase = CompilePhase.SEMANTIC_ANALYSIS)
public class ModelASTTransformationJ implements ASTTransformation, CompilationUnitAware {


    private CompilationUnit compilationUnit;

    private EasyTypesRegistry easyTypesRegistry;

    private static final String CSN = ModelASTTransformationJ.class.getSimpleName();

    // REVIEWME: not sure log4j is enabled during standalone compilation
    private static final Logger LOG = LoggerFactory.getLogger(ModelASTTransformationJ.class);

    public ModelASTTransformationJ() {
        if (Registry.isCurrentTenantStarted()) {
            this.easyTypesRegistry = (EasyTypesRegistry)Registry.getCoreApplicationContext().getBean("easyTypesRegistry");
        } else {
            LOG.debug("no tenant started, ast transformation for {} are switched off", ModelASTTransformationJ.class.getName());
        }
    }

    String getAnnotation(AnnotationNode annotation, String attribute) {
        var expression = annotation.getMember(attribute);
        return expression != null ? expression.getText() : null;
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

        var baseType = getAnnotation(annotationNode,"baseType");
        if (baseType != null) {
            LOG.debug("defining superclass {} for {}",baseType, classNode);
            classNode.setSuperClass(ClassHelper.make(baseType));
        }

        if (easyTypesRegistry != null) {

            var code = getAnnotation(annotationNode,"code");
            if (code != null) {
                var modelClass = easyTypesRegistry.getModelClass(code);
                if (modelClass != null) {
                    LOG.debug("type {} corresponds to {}",code, modelClass);
                    if (classNode.getSuperClass() != null && !classNode.getSuperClass().getName().equals(modelClass.getName())) {
                        LOG.debug("changing superclass for {} from {} to {}",classNode, classNode.getSuperClass(), modelClass.getName());
                        classNode.setSuperClass(new ClassNode(modelClass));
                    }
                }
            }

        } else {

            System.out.printf("{} > check of easyTypesRegistry skipped cause this is standalone compilation",ModelASTTransformationJ.class.getSimpleName());

        }

    }

    @Override
    public void setCompilationUnit(CompilationUnit unit) {
        this.compilationUnit = unit;
    }

}
