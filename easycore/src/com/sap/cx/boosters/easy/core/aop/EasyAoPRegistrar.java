package com.sap.cx.boosters.easy.core.aop;

import org.aopalliance.aop.Advice;

public interface EasyAoPRegistrar {

    void register(String beanName, String expression, Advice advice);

}
