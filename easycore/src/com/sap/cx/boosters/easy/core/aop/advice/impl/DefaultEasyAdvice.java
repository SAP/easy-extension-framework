package com.sap.cx.boosters.easy.core.aop.advice.impl;

import com.sap.cx.boosters.easy.core.aop.advice.EasyAdvice;
import de.hybris.platform.core.Registry;
import de.hybris.platform.util.Config;
import org.aopalliance.intercept.MethodInvocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

public class DefaultEasyAdvice implements EasyAdvice {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyAdvice.class);

    @Override
    public final Object invoke(MethodInvocation invocation) throws Throwable {
        LOG.debug("Before invoking the method.");
        Method method = invocation.getMethod();
        var declaringClass = method.getDeclaringClass();
        String aopEnabledPropertyKey = String.format("easy.aop.%s.%s.enabled", declaringClass.getName(), method.getName());
        Object returnValue;
        LOG.debug("Aop enabled property key: {}, value: {}", aopEnabledPropertyKey, Config.getBoolean(aopEnabledPropertyKey, false));
        if (Config.getBoolean(aopEnabledPropertyKey, false)) {
            String adviceBeanPropertyKey = String.format("easy.aop.%s.%s.advice", declaringClass.getName(), method.getName());
            String adviceBean = Config.getString(adviceBeanPropertyKey, "easyAdvice");
            EasyAdvice advice = Registry.getApplicationContext().getBean(adviceBean, EasyAdvice.class);
            LOG.debug("Easy Aop advice: {}", advice);
            returnValue = advice.execute(invocation);
        } else {
            returnValue = invocation.proceed();
        }
        LOG.debug("After invoking the method.");
        return returnValue;
    }

    @Override
    public Object execute(MethodInvocation invocation) throws Throwable {
        return invocation.proceed();
    }
}
