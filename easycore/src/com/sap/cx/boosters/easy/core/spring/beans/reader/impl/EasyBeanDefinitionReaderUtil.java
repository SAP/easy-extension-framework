package com.sap.cx.boosters.easy.core.spring.beans.reader.impl;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import de.hybris.platform.core.Registry;
import de.hybris.platform.spring.HybrisContextLoaderListener;
import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import java.util.Collections;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import static org.springframework.util.ReflectionUtils.findField;
import static org.springframework.util.ReflectionUtils.makeAccessible;

// TODO: see com.sap.cx.boosters.easy.core.spring.beans.reader.impl.DefaultEasyBeanDefinitionReaderFactory.createReader
public class EasyBeanDefinitionReaderUtil {

    private static GroovyBeanDefinitionReader EASY_CORE_BEAN_FACTORY = buildBeanDefinitionReader(Registry.getApplicationContext());

    private static GroovyBeanDefinitionReader REST_CORE_BEAN_FACTORY = buildBeanDefinitionReader(getContext("/easyrest"));

    private static Map<String,GroovyBeanDefinitionReader> WEB_CORE_BEAN_FACTORY_MAP = getContexts().values().stream().collect(Collectors.toMap(
            it -> it.getApplicationName(),
            it -> buildBeanDefinitionReader(it)
    ));

    private static GroovyBeanDefinitionReader buildBeanDefinitionReader(ApplicationContext context) {
        return new GroovyBeanDefinitionReader((BeanDefinitionRegistry) ((ConfigurableApplicationContext)context).getBeanFactory());
    }

    /**
     * Retrieves the list of web application context from the context loader
     *
     * @return the map of web application contexts
     */
    public static Map<ClassLoader, WebApplicationContext> getContexts() {
        try {
            final var field = findField(ContextLoader.class, "currentContextPerThread");
            if (null != field) {
                makeAccessible(field);
                return (Map<ClassLoader, WebApplicationContext>) field.get(HybrisContextLoaderListener.class);
            }
        } catch (IllegalAccessException exception) {
            throw new EasyExtensionTaskProcessingException(exception.getMessage(), exception);
        }
        return Collections.emptyMap();
    }

    /**
     * Retrieves a specific web application context from the context loader
     *
     * @return the map of web application contexts
     * @throws NoSuchElementException – if no context is found
     */
    private static WebApplicationContext getContext(String name) {
        return getContexts().entrySet().stream().map(it -> it.getValue()).filter(it -> it.getApplicationName().equals(name)).findAny().orElseThrow();
    }

    /**
     * Reads beans definition to add to spring core context
     *
     * @param closure
     */
    public static void easyCoreBeans(@DelegatesTo(DefaultListableBeanFactory.class) Closure closure) {
        EASY_CORE_BEAN_FACTORY.beans(closure);
    }

    /**
     * Reads beans definition to add to spring web REST context
     *
     * @param closure
     */
    public static void easyRESTBeans(@DelegatesTo(DefaultListableBeanFactory.class) Closure closure) {
        REST_CORE_BEAN_FACTORY.beans(closure);
    }

    /**
     * Reads beans definition to add to spring web context
     *
     * @param closure
     */
    public static void easyWebBeans(String context, @DelegatesTo(DefaultListableBeanFactory.class) Closure closure) throws EasyCoreException {
        if (WEB_CORE_BEAN_FACTORY_MAP.containsKey(context)) {
            WEB_CORE_BEAN_FACTORY_MAP.get(context).beans(closure);
        } else {
            // TODO: context not fond
            throw new EasyCoreException(String.format("Invalid web context %s", context));
        }
    }

}
