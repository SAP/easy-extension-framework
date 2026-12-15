package com.sap.cx.boosters.easy.core.spring.beans.postprocessors;

import com.sap.cx.boosters.easy.core.spring.beans.postprocessors.annotations.Alias;
import com.sap.cx.boosters.easy.core.spring.beans.postprocessors.annotations.Parent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Optional;

public class EasyBeanFactoryPostProcessor implements BeanFactoryPostProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyBeanFactoryPostProcessor.class);

    @Override
    public void postProcessBeanFactory(final ConfigurableListableBeanFactory beanFactory) throws BeansException {

        final var beanDefinitionNames = beanFactory.getBeanDefinitionNames();

        Arrays.asList(beanDefinitionNames).forEach(beanName -> {

            final var beanDefinition = beanFactory.getBeanDefinition(beanName);

            try {

                final var clazz = Thread.currentThread().getContextClassLoader().loadClass(beanDefinition.getBeanClassName());

                final var parent = Optional.ofNullable(AnnotationUtils.findAnnotation(clazz, Parent.class));
                parent.ifPresent(p -> {
                    if (StringUtils.hasText(p.value())) beanDefinition.setParentName(p.value());
                });

                final var alias = Optional.ofNullable(AnnotationUtils.findAnnotation(clazz, Alias.class));
                alias.ifPresent(a -> {
                    if (StringUtils.hasText(a.value())) beanFactory.registerAlias(beanName, a.value());
                });

            } catch (ClassNotFoundException exception) {
                LOG.error("Error loading class for bean {}", beanName, exception);
            }

        });

    }

}
