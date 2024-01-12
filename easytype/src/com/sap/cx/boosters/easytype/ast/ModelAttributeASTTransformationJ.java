package com.sap.cx.boosters.easytype.ast;

import groovy.lang.GroovyClassLoader;
import groovy.transform.CompilationUnitAware;
import org.codehaus.groovy.ast.*;
import org.codehaus.groovy.ast.expr.MethodCallExpression;
import org.codehaus.groovy.ast.stmt.BlockStatement;
import org.codehaus.groovy.ast.stmt.ReturnStatement;
import org.codehaus.groovy.control.CompilationUnit;
import org.codehaus.groovy.control.CompilePhase;
import org.codehaus.groovy.control.SourceUnit;
import org.codehaus.groovy.transform.AbstractASTTransformation;
import org.codehaus.groovy.transform.GroovyASTTransformation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GroovyASTTransformation(phase = CompilePhase.SEMANTIC_ANALYSIS)
public class ModelAttributeASTTransformationJ extends AbstractASTTransformation implements CompilationUnitAware {

    private CompilationUnit compilationUnit;

    private static final String CSN = ModelAttributeASTTransformationJ.class.getSimpleName();

    // REVIEWME: not sure log4j is enabled during standalone compilation
    private static final Logger LOG = LoggerFactory.getLogger(ModelAttributeASTTransformationJ.class);

    @Override
    public void visit(ASTNode[] astNodes, SourceUnit sourceUnit) {

        // reference to the classloader
        final GroovyClassLoader classLoader = compilationUnit != null ? compilationUnit.getTransformLoader() : sourceUnit.getClassLoader();
        LOG.debug("nodes: {}, source: {}, classLoader: {}",astNodes, sourceUnit, classLoader);

        var annotationNode = (AnnotationNode)astNodes[0];
        var fieldNode = (FieldNode)astNodes[1];

        final var qualifierExpression = annotationNode.getMember("qualifier");
        final String qualifier;

        if (qualifierExpression != null && qualifierExpression.getText() != null) {
            qualifier = qualifierExpression.getText();
        } else {
            qualifier = fieldNode.getName();
        }

        var declaringClass = fieldNode.getDeclaringClass();

        // removing properties

        var propertyNode = declaringClass.getProperty(fieldNode.getName());
        if (propertyNode != null) {
            declaringClass.getProperties().remove(propertyNode);
        }

        declaringClass.removeField(fieldNode.getName());

        LOG.debug("field: {}, property: {}", fieldNode.getName(), propertyNode != null ? propertyNode.getName() : "-");

        // def properties = GeneralUtils.getInstanceProperties(declaringClass)
        // properties.each{
        //      println "${CSN} > propertyNode ${it}"
        // }

        LOG.debug("field: {}, annotation: {}", fieldNode.getName(), annotationNode);

        // declaringClass.getProperty(fieldNode.name).setSetterBlock(null)
        // declaringClass.getProperty(fieldNode.name).setGetterBlock(null)

        var read = annotationNode.getMember("read") != null ? annotationNode.getMember("read").getText() : "true";

        // adding getter
        if ("true".equals(read)) {

            // FIXME
            ReturnStatement code = null; // = macro { return getPersistenceContext().getPropertyValue(qualifier) }

            MethodNode methodNode =
                    new MethodNode(
                        "get${qualifier.capitalize()}",
                        ACC_PUBLIC,
                        ClassHelper.make(String.class),
                        new Parameter[0],
                        new ClassNode[0],
                        code
                    );

            /**
             *
             * example in java
             *
             * private static Statement createPrintlnAst(String message) {
             *     new ExpressionStatement(
             *         new MethodCallExpression(
             *             new VariableExpression("this"),
             *             new ConstantExpression("println"),
             *             new ArgumentListExpression(
             *                 new ConstantExpression(message)
             *             )
             *         )
             *     )
             * }
             *
             */

            fieldNode.getDeclaringClass().addMethod(methodNode);

        }

        var write = annotationNode.getMember("write") != null ? annotationNode.getMember("write").getText() : "true";

        // adding setter
        if ("true".equals(write)) {

            // FIXME
            BlockStatement code = null; // = macro(true) { getPersistenceContext().setPropertyValue(qualifier, qualifier) }

            MethodNode methodNode =
                    new MethodNode(
                        "set${qualifier.capitalize()}",
                        ACC_PUBLIC,
                        ClassHelper.VOID_TYPE,
                        new Parameter[] {new Parameter(fieldNode.getType(),fieldNode.getName())},
                        new ClassNode[0],
                        code
                    );

            fieldNode.getDeclaringClass().addMethod(methodNode);

        }

    }

    @Override
    public void setCompilationUnit(CompilationUnit unit) {
        this.compilationUnit = unit;
    }

}
