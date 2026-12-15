package com.sap.cx.boosters.easyrest.occ.converters;

import com.fasterxml.jackson.databind.ObjectMapper;
import groovy.lang.GroovySystem;
import groovy.lang.MetaProperty;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import reactor.util.annotation.NonNull;

import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.io.IOException;
import java.util.*;

public class GroovyAwareJsonHttpMessageConverter implements HttpMessageConverter<Object> {

    private final HttpMessageConverter<Object> jaxbConverter;
    private final ObjectMapper objectMapper;

    public GroovyAwareJsonHttpMessageConverter(HttpMessageConverter<Object> jaxbConverter, ObjectMapper objectMapper) {
        this.jaxbConverter = jaxbConverter;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean canRead(@NonNull Class<?> clazz, MediaType mediaType) {
        if (MediaType.APPLICATION_JSON.includes(mediaType) && isWsDTOClass(clazz)) {
            return true;
        }
        return jaxbConverter.canRead(clazz, mediaType);
    }

    @Override
    public boolean canWrite(@NonNull Class<?> clazz, MediaType mediaType) {
        if (MediaType.APPLICATION_JSON.includes(mediaType) && isWsDTOClass(clazz)) {
            return true;
        }
        return jaxbConverter.canWrite(clazz, mediaType);
    }

    @Override
    @NonNull
    public List<MediaType> getSupportedMediaTypes() {
        List<MediaType> supported = new ArrayList<>(jaxbConverter.getSupportedMediaTypes());
        if (!supported.contains(MediaType.APPLICATION_JSON)) {
            supported.add(MediaType.APPLICATION_JSON);
        }
        return supported;
    }

    @Override
    @NonNull
    public Object read(@NonNull Class<?> clazz, HttpInputMessage inputMessage)
            throws IOException, HttpMessageNotReadableException {
        if (MediaType.APPLICATION_JSON.includes(inputMessage.getHeaders().getContentType()) &&
                isWsDTOClass(clazz)) {
            return objectMapper.readValue(inputMessage.getBody(), clazz);
        }
        return jaxbConverter.read(clazz, inputMessage);
    }

    @Override
    public void write( @NonNull Object object, MediaType contentType,  @NonNull HttpOutputMessage outputMessage)
            throws IOException, HttpMessageNotWritableException {
        if (MediaType.APPLICATION_JSON.includes(contentType) && isWsDTO(object)) {
            Map<String, Object> merged = mergeJavaAndGroovyPropsRecursive(object, new IdentityHashMap<>());
            objectMapper.writeValue(outputMessage.getBody(), merged);
        } else {
            jaxbConverter.write(object, contentType, outputMessage);
        }
    }

    private boolean isWsDTO(Object obj) {
        return obj != null && obj.getClass().getSimpleName().endsWith("WsDTO");
    }

    private boolean isWsDTOClass(Class<?> clazz) {
        return clazz != null && clazz.getSimpleName().endsWith("WsDTO");
    }

    private Map<String, Object> mergeJavaAndGroovyPropsRecursive(Object obj, IdentityHashMap<Object, Object> visited) {
        if (obj == null || visited.containsKey(obj)) {
            return Collections.emptyMap();
        }
        visited.put(obj, Boolean.TRUE);

        Map<String, Object> merged = new LinkedHashMap<>();

        try {
            // Java bean props
            for (PropertyDescriptor pd : Introspector.getBeanInfo(obj.getClass(), Object.class).getPropertyDescriptors()) {
                String name = pd.getName();
                if ("class".equals(name)) {
                    continue; // skip class property
                }
                try {
                    Object value = pd.getReadMethod() != null ? pd.getReadMethod().invoke(obj) : null;
                    if (value != null) {
                        merged.put(name, wrapValueRecursive(value, visited));
                    }
                } catch (Exception ignore) {
                }
            }

            // Groovy meta props
            for (MetaProperty mp : GroovySystem.getMetaClassRegistry().getMetaClass(obj.getClass()).getProperties()) {
                String name = mp.getName();
                if ("class".equals(name) || merged.containsKey(name)) {
                    continue;
                }
                try {
                    Object value = mp.getProperty(obj);
                    if (value != null) {
                        merged.put(name, wrapValueRecursive(value, visited));
                    }
                } catch (Exception ignore) {
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Error merging properties for " + obj.getClass(), e);
        }

        return merged;
    }

    private Object wrapValueRecursive(Object value, IdentityHashMap<Object, Object> visited) {
        if (value == null || isSimpleValue(value)) {
            return value;
        }
        if (value instanceof Collection<?>) {
            List<Object> list = new ArrayList<>();
            for (Object elem : (Collection<?>) value) {
                Object wrapped = wrapValueRecursive(elem, visited);
                if (wrapped != null) {
                    list.add(wrapped);
                }
            }
            return list;
        }
        if (value.getClass().isArray()) {
            int len = java.lang.reflect.Array.getLength(value);
            List<Object> list = new ArrayList<>();
            for (int i = 0; i < len; i++) {
                Object wrapped = wrapValueRecursive(java.lang.reflect.Array.get(value, i), visited);
                if (wrapped != null) {
                    list.add(wrapped);
                }
            }
            return list;
        }
        if (value instanceof Map<?, ?>) {
            Map<Object, Object> map = new LinkedHashMap<>();
            ((Map<?, ?>) value).forEach((k, v) -> {
                Object wrapped = wrapValueRecursive(v, visited);
                if (wrapped != null) {
                    map.put(k, wrapped);
                }
            });
            return map;
        }
        if (isWsDTO(value)) {
            return mergeJavaAndGroovyPropsRecursive(value, visited);
        }
        return value;
    }

    private boolean isSimpleValue(Object value) {
        return value instanceof String ||
                value instanceof Number ||
                value instanceof Boolean ||
                value instanceof Character ||
                value.getClass().isEnum() ||
                value.getClass().getName().startsWith("java.time");
    }
}
