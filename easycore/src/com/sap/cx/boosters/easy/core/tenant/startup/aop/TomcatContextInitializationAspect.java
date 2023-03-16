package com.sap.cx.boosters.easy.core.tenant.startup.aop;

import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.ContextRefreshedEvent;

import javax.servlet.ServletContextEvent;

@Aspect
public class TomcatContextInitializationAspect {
    private static final Logger LOg = LoggerFactory.getLogger(TomcatContextInitializationAspect.class);
    @After("execution(void de.hybris.platform.spring.HybrisContextLoaderListener.contextInitialized()) && args(event)")
    public void afterContextInitialization(ServletContextEvent event) {
        LOg.info("***************************** Tomcat context initialized for context: {} ************************ ", event.getServletContext());
    }
}
