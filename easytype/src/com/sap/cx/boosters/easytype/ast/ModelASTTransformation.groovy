package com.sap.cx.boosters.easytype.ast

import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry
import de.hybris.platform.core.Registry
import de.hybris.platform.core.model.type.AtomicTypeModel
import de.hybris.platform.servicelayer.type.TypeService
import org.apache.groovy.ast.tools.ClassNodeUtils
import org.codehaus.groovy.ast.ASTNode
import org.codehaus.groovy.ast.AnnotationNode
import org.codehaus.groovy.ast.ClassHelper
import org.codehaus.groovy.ast.ClassNode
import org.codehaus.groovy.ast.MethodNode
import org.codehaus.groovy.ast.Parameter
import org.codehaus.groovy.ast.stmt.BlockStatement
import org.codehaus.groovy.ast.stmt.ReturnStatement
import org.codehaus.groovy.ast.tools.GeneralUtils
import org.codehaus.groovy.control.CompilationUnit
import org.codehaus.groovy.control.CompilePhase
import org.codehaus.groovy.control.SourceUnit
import org.codehaus.groovy.transform.ASTTransformation
import org.codehaus.groovy.transform.GroovyASTTransformation
import org.slf4j.Logger
import org.slf4j.LoggerFactory

import static groovyjarjarasm.asm.Opcodes.*

// REVIEWME: check what phase is best to apply the transformation
@GroovyASTTransformation(phase = CompilePhase.SEMANTIC_ANALYSIS)
class ModelASTTransformation implements ASTTransformation, groovy.transform.CompilationUnitAware  {

    private CompilationUnit compilationUnit;

    private EasyTypesRegistry easyTypesRegistry;

    private TypeService typeService;

    static final String CSN = ModelASTTransformation.simpleName

    static final Logger LOG = LoggerFactory.getLogger(ModelASTTransformationJ.class);

    ModelASTTransformation() {
        if (Registry.isCurrentTenantStarted()) {
            this.easyTypesRegistry = (EasyTypesRegistry)Registry.coreApplicationContext.getBean("easyTypesRegistry")
            this.typeService = (TypeService)Registry.coreApplicationContext.getBean("typeService")
        } else {
            LOG.debug("no tenant started, ast transformation for {} are switched off", ModelASTTransformationJ.name)
            println "no tenant started, ast transformation for ${ModelASTTransformationJ.name} are switched off"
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

        println "${CSN} methods defined by ${classNode}:"
        classNode.methods.each {println "  ${it}"}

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

                    def currentModelClassNode = new ClassNode(modelClass)
                    def attributeDescriptors = typeService.getAttributeDescriptorsForType(typeService.getComposedTypeForCode(code))

                    attributeDescriptors.each {ad ->

                        // REVIEWME
                        // de.hybris.bootstrap.codegenerator.model.ModelGetterWriter.generateMethodName

                        def getterMethodName = "${ad.attributeType.name == Boolean.name ? 'is' : 'get'}${ad.qualifier.capitalize()}"

                        if (ad.readable && classNode.getGetterMethod(getterMethodName) == null) {

                            println "${CSN} adding getter method ${getterMethodName}"

                            def misssingGetter = currentModelClassNode.getSetterMethod(getterMethodName)

                            if (misssingGetter) {

                                /*
                                ReturnStatement getStatement = macro { return getPersistenceContext().getPropertyValue(ad.qualifier) }

                                MethodNode getterNode =
                                        new MethodNode(
                                                getterMethodName,
                                                ACC_PUBLIC,
                                                misssingGetter.returnType,
                                                [] as Parameter[],
                                                [] as ClassNode[],
                                                getStatement)
                                */

                                classNode.addMethod(misssingGetter)

                            } else {
                                println "${CSN} skipping getter method ${getterMethodName}"
                            }
                        }

                        // REVIEWME
                        // de.hybris.bootstrap.codegenerator.model.ModelSetterWriter.generateMethodName
                        def setterMethod = "set${ad.qualifier.capitalize()}"
                        if (ad.writable && classNode.getSetterMethod(setterMethod) == null) {

                            println "${CSN} adding setter method ${setterMethod}"

                            def missingSetter = currentModelClassNode.getSetterMethod(setterMethod)

                            if (missingSetter) {

                                /*
                                BlockStatement setStatement = macro(true) { getPersistenceContext().setPropertyValue(ad.qualifier,value) }

                                new BlockStatement()

                                MethodNode setterNode =
                                        new MethodNode(
                                                setterMethod,
                                                ACC_PUBLIC,
                                                ClassHelper.VOID_TYPE,
                                                missingSetter.parameters,
                                                [] as ClassNode[],
                                                setStatement)

                                 */

                                classNode.addMethod(missingSetter)

                            } else {
                                println "${CSN} skipping setter method ${setterMethod}"
                            }
                        }

                    }

                    // if (classNode.getSuperClass() != null && classNode.superClass.name != modelClass.name) {
                    //     LOG.debug("changing superclass for {} from {} to {}", classNode, classNode.superClass, modelClass.name)
                    //     classNode.setSuperClass(new ClassNode(modelClass))
                    // }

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
