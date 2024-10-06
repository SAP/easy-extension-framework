package com.sap.cx.boosters.easy.core.aop.impl;

import com.sap.cx.boosters.easy.core.aop.EasyAoPRegistrar;
import de.hybris.platform.core.Registry;
import org.aopalliance.aop.Advice;
import org.springframework.aop.PointcutAdvisor;
import org.springframework.aop.aspectj.AspectJExpressionPointcut;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.beans.factory.support.GenericBeanDefinition;
import org.springframework.context.ConfigurableApplicationContext;

public class DefaultEasyAoPRegistrar implements EasyAoPRegistrar {

    @Override
    public void register(String beanName, String expression, Advice advice) {
        ConfigurableApplicationContext context = (ConfigurableApplicationContext) Registry.getApplicationContext();
        DefaultListableBeanFactory beanFactory = (DefaultListableBeanFactory) context.getBeanFactory();

        ProxyFactory proxyFactory = new ProxyFactory(beanFactory.getBean(beanName));
        AspectJExpressionPointcut pointcut = new AspectJExpressionPointcut();
        pointcut.setExpression(expression);
        PointcutAdvisor advisor = new DefaultPointcutAdvisor(pointcut, advice);
        proxyFactory.addAdvisor(0, advisor);

        var proxyBean = proxyFactory.getProxy();

        var beanDefinition = new GenericBeanDefinition();
        beanDefinition.setBeanClass(proxyBean.getClass());
        beanDefinition.setInstanceSupplier(() -> proxyBean);

        beanFactory.removeBeanDefinition(beanName);
        beanFactory.registerBeanDefinition(beanName, beanDefinition);
    }
}
