package com.sap.cx.boosters.easy.core.annotations;

import org.codehaus.groovy.transform.GroovyASTTransformationClass;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// REVIEWME this is supposed to be in easytypes extension

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
@GroovyASTTransformationClass("com.sap.cx.boosters.easytype.ast.ModelAttributeASTTransformation")
public @interface ModelAttribute {

    String qualifier() default "";

    boolean read() default true;

    boolean write() default true;

    boolean unique() default false;

    boolean initial() default false;

    boolean optional() default true;

    boolean partof() default false;

    PersistenceType persistence() default PersistenceType.PROPERTY;

    String column() default "";

}
