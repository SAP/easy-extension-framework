package com.sap.cx.boosters.easy.core.spring;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import de.hybris.platform.spring.HybrisContextLoaderListener;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.FrameworkServlet;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.springframework.util.ReflectionUtils.findField;
import static org.springframework.util.ReflectionUtils.makeAccessible;

/**
 *
 * This class need to be a Java class cause it's imported into other Java classes
 * hybris ant historical compilation of hybris doesn't seem to use groovy - java joint compilation,
 * just yavac and groovyc are executed sequentially
 *
 * add mvc contexts
 * com.sap.cx.boosters.easy.core.spring.WebApplicationContextsUtil.contexts.each{k,v ->
 *   println v
 *   v.servletContext.attributeNames.findAll{it.startsWith(org.springframework.web.servlet.FrameworkServlet.SERVLET_CONTEXT_PREFIX)}.each{
 *     println "  ${it - org.springframework.web.servlet.FrameworkServlet.SERVLET_CONTEXT_PREFIX}"
 *   }
 * }
 * null
 *
 */
public class WebApplicationContextsUtil {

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

    public static Map<String, WebApplicationContext> getSpringWebContexts() {
        var springWebContextMap = new HashMap<String,WebApplicationContext>();
        WebApplicationContextsUtil.getContexts().values().forEach( context -> {
            springWebContextMap.put(context.getApplicationName(),context);
            var attributeNames = context.getServletContext().getAttributeNames();
            while (attributeNames.hasMoreElements()) {
                var attributeName = attributeNames.nextElement();
                if (attributeName.startsWith(FrameworkServlet.SERVLET_CONTEXT_PREFIX)) {
                    var value = context.getServletContext().getAttribute(attributeName);
                    if (value instanceof WebApplicationContext) {
                        var key = context.getApplicationName() + "/" + attributeName.substring(DispatcherServlet.WEB_APPLICATION_CONTEXT_ATTRIBUTE.length());
                        springWebContextMap.put(key,(WebApplicationContext)value);
                    }
                }
            }
        });
        return springWebContextMap;
    }

    /**
     * Retrieves a specific web application context from the context loader
     *
     * @return the map of web application contexts
     * @throws NoSuchElementException – if no context is found
     */
    public static WebApplicationContext getContext(String name) {
        return getContexts().entrySet().stream().map(it -> it.getValue()).filter(it -> it.getApplicationName().equals(name)).findAny().orElseThrow();
    }

}
