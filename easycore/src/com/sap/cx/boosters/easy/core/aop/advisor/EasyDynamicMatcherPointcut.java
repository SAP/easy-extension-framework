package com.sap.cx.boosters.easy.core.aop.advisor;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.springframework.aop.ClassFilter;
import org.springframework.aop.MethodMatcher;
import org.springframework.aop.Pointcut;
import org.springframework.aop.aspectj.AspectJExpressionPointcut;
import org.springframework.aop.support.Pointcuts;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;


public class EasyDynamicMatcherPointcut implements Pointcut {

    private ConfigurationService configurationService;

    private Pointcut combinedPointcut;

    @Override
    public ClassFilter getClassFilter() {
        return combinedPointcut.getClassFilter();
    }

    @Override
    public MethodMatcher getMethodMatcher() {
        return combinedPointcut.getMethodMatcher();
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    @PostConstruct
    public void init() {
        List<Pointcut> pointcuts = new ArrayList<>();
        // Dynamically load all properties starting with the prefix "easy.aop.pointcut.expression"
        var configuration = configurationService.getConfiguration();
        for (Iterator<String> it = configuration.getKeys("easy.aop.pointcut.expression"); it.hasNext(); ) {

            AspectJExpressionPointcut pointcut = new AspectJExpressionPointcut();
            pointcut.setExpression(configuration.getString(it.next()));
            pointcuts.add(pointcut);
        }
        AspectJExpressionPointcut defaultPointcut = new AspectJExpressionPointcut();
        defaultPointcut.setExpression("execution(* some.non.existent.package.structure..*(..))");

        combinedPointcut = defaultPointcut;
        pointcuts.forEach(pointcut -> combinedPointcut = Pointcuts.union(combinedPointcut, pointcut));

    }
}
