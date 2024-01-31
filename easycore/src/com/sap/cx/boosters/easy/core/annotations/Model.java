package com.sap.cx.boosters.easy.core.annotations;

import org.codehaus.groovy.transform.GroovyASTTransformationClass;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// REVIEWME this is supposed to be in easytypes extension

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@GroovyASTTransformationClass("com.sap.cx.boosters.easytype.ast.ModelRegistryASTTransformation")
public @interface Model {

    String code() default "";

    String baseType() default "";

    String table() default "";

    int typeCode() default -1;

}
