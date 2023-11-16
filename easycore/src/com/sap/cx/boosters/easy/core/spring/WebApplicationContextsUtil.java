package com.sap.cx.boosters.easy.core.spring;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import de.hybris.platform.spring.HybrisContextLoaderListener;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import java.util.Collections;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.springframework.util.ReflectionUtils.findField;
import static org.springframework.util.ReflectionUtils.makeAccessible;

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
