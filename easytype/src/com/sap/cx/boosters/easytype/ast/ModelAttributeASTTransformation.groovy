package com.sap.cx.boosters.easytype.ast

import groovy.transform.CompilationUnitAware
import org.codehaus.groovy.ast.*
import org.codehaus.groovy.ast.stmt.BlockStatement
import org.codehaus.groovy.ast.stmt.ReturnStatement
import org.codehaus.groovy.control.CompilationUnit
import org.codehaus.groovy.control.CompilePhase
import org.codehaus.groovy.control.SourceUnit
import org.codehaus.groovy.transform.AbstractASTTransformation
import org.codehaus.groovy.transform.GroovyASTTransformation
import org.slf4j.Logger
import org.slf4j.LoggerFactory

// REVIEWME: check what phase is best to apply the transformation
@GroovyASTTransformation(phase = CompilePhase.SEMANTIC_ANALYSIS)
class ModelAttributeASTTransformation extends AbstractASTTransformation implements CompilationUnitAware {

    CompilationUnit compilationUnit

    private static final String CSN = ModelAttributeASTTransformation.simpleName

    private static final Logger LOG = LoggerFactory.getLogger(ModelAttributeASTTransformation)

    @Override
    void visit(ASTNode[] nodes, SourceUnit source) {

        final GroovyClassLoader classLoader = compilationUnit != null ? compilationUnit.getTransformLoader() : source.getClassLoader();

        println "${CSN} > nodes: ${nodes}, source: ${source}, classLoader: ${classLoader}"

        def annotationNode = (AnnotationNode)nodes[0]
        def fieldNode = (FieldNode)nodes[1]
        def qualifier = annotationNode.getMember('qualifier')?.text ?: fieldNode.name
        def declaringClass = fieldNode.getDeclaringClass()

        // removing properties

        def propertyNode = declaringClass.getProperty(fieldNode.name)
        if (propertyNode) {
            declaringClass.getProperties().remove(propertyNode)
        }

        declaringClass.removeField(fieldNode.name)

        println "${CSN} > field: ${fieldNode.name}, property: ${propertyNode?.name}"

        // def properties = GeneralUtils.getInstanceProperties(declaringClass)
        // properties.each{
        //      println "${CSN} > propertyNode ${it}"
        // }

        println "${CSN} > field: ${fieldNode.name}, annotation: ${annotationNode}"

        // declaringClass.getProperty(fieldNode.name).setSetterBlock(null)
        // declaringClass.getProperty(fieldNode.name).setGetterBlock(null)

        // FIXME no support for localized attribute here

        // adding getter
        if ('true' == annotationNode.getMember('read').text) {

            ReturnStatement code = macro { return getPersistenceContext().getPropertyValue(qualifier) }

            MethodNode methodNode =
                    new MethodNode(
                            "get${qualifier.capitalize()}",
                            ACC_PUBLIC,
                            ClassHelper.make(String),
                            [] as Parameter[],
                            [] as ClassNode[],
                            code)

            fieldNode.getDeclaringClass().addMethod(methodNode)

        }

        // adding setter
        if ('true' == annotationNode.getMember('write').text) {

            // FIXME
            BlockStatement code = macro(true) { getPersistenceContext().setPropertyValue(qualifier, qualifier) }

            MethodNode methodNode =
                     new MethodNode(
                             "set${qualifier.capitalize()}",
                             ACC_PUBLIC,
                             ClassHelper.VOID_TYPE,
                             [new Parameter(fieldNode.getType(),fieldNode.name)] as Parameter[],
                             [] as ClassNode[],
                             code)

            fieldNode.getDeclaringClass().addMethod(methodNode)

        }

    }

    @Override
    void setCompilationUnit(CompilationUnit unit) {
        this.compilationUnit = unit
    }

}
