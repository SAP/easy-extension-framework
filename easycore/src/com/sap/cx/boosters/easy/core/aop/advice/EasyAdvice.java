package com.sap.cx.boosters.easy.core.aop.advice;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;

public interface EasyAdvice extends MethodInterceptor {

    Object execute(MethodInvocation invocation) throws Throwable;
}
