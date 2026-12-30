/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.ast

import com.sap.cx.boosters.easytype.model.EasyModelProperties
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry
import de.hybris.platform.core.HybrisEnumValue
import de.hybris.platform.core.Registry
import de.hybris.platform.core.model.ItemModel
import groovy.transform.CompilationUnitAware
import org.codehaus.groovy.ast.ASTNode
import org.codehaus.groovy.ast.AnnotationNode
import org.codehaus.groovy.ast.ClassHelper
import org.codehaus.groovy.ast.ClassNode
import org.codehaus.groovy.control.CompilationUnit
import org.codehaus.groovy.control.CompilePhase
import org.codehaus.groovy.control.SourceUnit
import org.codehaus.groovy.transform.ASTTransformation
import org.codehaus.groovy.transform.GroovyASTTransformation
import org.slf4j.Logger
import org.slf4j.LoggerFactory

import java.lang.reflect.Modifier

import static org.codehaus.groovy.ast.tools.GeneralUtils.*

@GroovyASTTransformation(phase = CompilePhase.SEMANTIC_ANALYSIS)
class ModelRegistryASTTransformation implements ASTTransformation, CompilationUnitAware {

    private static final Logger LOG = LoggerFactory.getLogger(ModelRegistryASTTransformation)

    private CompilationUnit compilationUnit

    private EasyTypesRegistry easyTypesRegistry

    ModelRegistryASTTransformation() {
        if (Registry.isCurrentTenantStarted()) {
            LOG.debug('initialization of {} [RUNTIME COMPILATION]%n', ModelRegistryASTTransformation)
            this.easyTypesRegistry = (EasyTypesRegistry)Registry.getCoreApplicationContext().getBean('easyTypesRegistry')
        } else {
            LOG.debug('no tenant started, ast transformation for {} are switched off', ModelRegistryASTTransformation.simpleName)
        }
    }

    @Override
    void visit(ASTNode[] astNodes, SourceUnit sourceUnit) {

        addGetProperty((ClassNode) astNodes[1])

        if (!Registry.isCurrentTenantStarted()) {
            return
        } else if (Registry.isCurrentTenantStarted() && easyTypesRegistry == null) {
            this.easyTypesRegistry = (EasyTypesRegistry)Registry.getCoreApplicationContext().getBean('easyTypesRegistry')
        }

        // reference to the classloader
        final GroovyClassLoader classLoader = compilationUnit != null ? compilationUnit.getTransformLoader() : sourceUnit.getClassLoader()
        LOG.debug('nodes: {}, source: {}, classLoader: {}',astNodes, sourceUnit, classLoader)

        def annotationNode = (AnnotationNode)astNodes[0]
        def classNode = (ClassNode)astNodes[1]

        LOG.debug('classNode: {}, annotationNode: {}',classNode, annotationNode)

        def code = getAnnotation(annotationNode,'code')

        if (isModel(classNode)) {
            if (code != null) {
                easyTypesRegistry.registerGroovyModelClass(code, classNode.getName())
            } else if (isEnum(classNode)) {
                // for enum code can be omitted
                easyTypesRegistry.registerGroovyModelClass(classNode.nameWithoutPackage, classNode.getName())
            }
        }

    }

    /**
     * See {@link EasyModelProperties}
     */
    private void addGetProperty(ClassNode classNode) {
        def parameter = param(ClassHelper.STRING_TYPE, 'name')
        if (classNode.interface || isEnum(classNode) || !isModel(classNode) || classNode.getDeclaredMethod('getProperty', params(parameter)) != null) {
            return
        }
        def getter = callX(callThisX('getMetaClass'), 'getProperty', args(varX('this'), varX(parameter)))
        def attribute = callSuperX('getProperty', varX(parameter))
        def hasGetter = callX(ClassHelper.make(EasyModelProperties), 'hasGetter', args(varX('this'), varX(parameter)))
        classNode.addMethod('getProperty', Modifier.PUBLIC, ClassHelper.OBJECT_TYPE, params(parameter), ClassNode.EMPTY_ARRAY, returnS(ternaryX(hasGetter, getter, attribute)))
    }

    protected String getAnnotation(AnnotationNode annotation, String attribute) {
        var expression = annotation.getMember(attribute)
        return expression != null ? expression.getText() : null
    }

    protected isModel(ClassNode classNode) {
        if (isEnum(classNode)) {
            return true
        }
        var c = classNode
        while (c != null) {
            if (ItemModel.name == c.name) {
                return true
            }
            c = c.superClass
        }
        return false
    }

    protected isEnum(ClassNode classNode) {
        return classNode.interfaces?.name?.contains(HybrisEnumValue.name)
    }

    @Override
    void setCompilationUnit(CompilationUnit unit) {
        this.compilationUnit = unit
    }

}
