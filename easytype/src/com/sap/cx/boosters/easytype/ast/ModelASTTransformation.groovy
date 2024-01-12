package com.sap.cx.boosters.easytype.ast

import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry
import de.hybris.platform.core.Registry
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

// REVIEWME: check what phase is best to apply the transformation
@GroovyASTTransformation(phase = CompilePhase.SEMANTIC_ANALYSIS)
class ModelASTTransformation implements ASTTransformation, groovy.transform.CompilationUnitAware  {

    private CompilationUnit compilationUnit;

    private EasyTypesRegistry easyTypesRegistry;

    static final String CSN = ModelASTTransformation.simpleName

    static final Logger LOG = LoggerFactory.getLogger(ModelASTTransformationJ.class);

    ModelASTTransformation() {
        if (Registry.isCurrentTenantStarted()) {
            this.easyTypesRegistry = (EasyTypesRegistry)Registry.coreApplicationContext.getBean("easyTypesRegistry")
        } else {
            LOG.debug("no tenant started, ast transformation for {} are switched off", ModelASTTransformationJ.name)
        }
    }

    String getAnnotation(AnnotationNode annotation, String attribute) {
        var expression = annotation.getMember(attribute)
        return expression != null ? expression.text : null
    }

    @Override
    void visit(ASTNode[] astNodes, SourceUnit sourceUnit) {

        // reference to the classloader
        final GroovyClassLoader classLoader = compilationUnit != null ? compilationUnit.transformLoader : sourceUnit.classLoader
        LOG.debug("nodes: {}, source: {}, classLoader: {}",astNodes, sourceUnit, classLoader)
        println "${CSN} > nodes: ${astNodes}, source: ${sourceUnit}, classLoader: ${classLoader}"

        var annotationNode = (AnnotationNode)astNodes[0]
        var classNode = (ClassNode)astNodes[1]

        var baseType = getAnnotation(annotationNode,'baseType')
        if (baseType != null) {
            LOG.debug("defining superclass {} for {}",baseType, classNode)
            println "defining superclass ${baseType} for ${classNode}"
            classNode.setSuperClass(ClassHelper.make(baseType))
        }

        if (easyTypesRegistry != null) {

            var code = getAnnotation(annotationNode, 'code')
            if (code != null) {
                var modelClass = easyTypesRegistry.getModelClass(code)
                if (modelClass != null) {
                    LOG.debug("type {} corresponds to {}", code, modelClass);
                    if (classNode.getSuperClass() != null && classNode.superClass.name != modelClass.name) {
                        LOG.debug("changing superclass for {} from {} to {}", classNode, classNode.superClass, modelClass.name)
                        classNode.setSuperClass(new ClassNode(modelClass))
                    }
                }
            }

        } else {

            println "${CSN} > check of easyTypesRegistry skipped cause this is standalone compilation"

        }

    }

    @Override
    void setCompilationUnit(CompilationUnit unit) {
        this.compilationUnit = unit;
    }

}
