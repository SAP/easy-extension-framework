package com.sap.cx.boosters.easyrest.occ.converters;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import de.hybris.platform.webservicescommons.jaxb.adapters.DateAdapter;
import groovy.lang.GroovyObject;
import groovy.lang.GroovySystem;
import groovy.lang.MetaProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.lang.NonNull;

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Array;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Adds the properties that easy extensions add to the WsDTO classes with their meta class to the JSON of OCC.
 * <p>
 * Everything else is left to the converter of SAP Commerce, so that an answer without such properties, and each request,
 * is the same as without the easy framework: its format of dates and its filters stay in place.
 * WsDTO classes written in Groovy are not known to that converter and are handled here.
 */
public class GroovyAwareJsonHttpMessageConverter implements HttpMessageConverter<Object> {

    private static final Logger LOG = LoggerFactory.getLogger(GroovyAwareJsonHttpMessageConverter.class);

    private static final Set<String> IGNORED_PROPERTIES = Set.of("class", "metaClass");

    private final HttpMessageConverter<Object> jaxbConverter;
    private final ObjectMapper objectMapper;
    private final DateAdapter dateAdapter = new DateAdapter();

    public GroovyAwareJsonHttpMessageConverter(HttpMessageConverter<Object> jaxbConverter, ObjectMapper objectMapper) {
        this.jaxbConverter = jaxbConverter;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean canRead(@NonNull Class<?> clazz, MediaType mediaType) {
        return isGroovyWsDTO(clazz, mediaType) || jaxbConverter.canRead(clazz, mediaType);
    }

    @Override
    public boolean canWrite(@NonNull Class<?> clazz, MediaType mediaType) {
        return isGroovyWsDTO(clazz, mediaType) || jaxbConverter.canWrite(clazz, mediaType);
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
        if (isGroovyWsDTO(clazz, inputMessage.getHeaders().getContentType())) {
            return objectMapper.readValue(inputMessage.getBody(), clazz);
        }
        return jaxbConverter.read(clazz, inputMessage);
    }

    @Override
    public void write(@NonNull Object object, MediaType contentType, @NonNull HttpOutputMessage outputMessage)
            throws IOException, HttpMessageNotWritableException {
        if (!MediaType.APPLICATION_JSON.includes(contentType) || !isWsDTO(object)
                || !anyInGraph(object, dto -> dto instanceof GroovyObject || !getAddedProperties(dto).isEmpty())) {
            jaxbConverter.write(object, contentType, outputMessage);
            return;
        }
        final JsonNode json = toJson(object, newIdentitySet());
        outputMessage.getHeaders().setContentType(contentType == null || contentType.isWildcardType() ? MediaType.APPLICATION_JSON : contentType);
        objectMapper.writeValue(outputMessage.getBody(), json);
    }

    private boolean isWsDTO(Object obj) {
        return obj != null && isWsDTOClass(obj.getClass());
    }

    private boolean isWsDTOClass(Class<?> clazz) {
        return clazz != null && clazz.getSimpleName().endsWith("WsDTO");
    }

    private boolean isGroovyWsDTO(Class<?> clazz, MediaType mediaType) {
        return MediaType.APPLICATION_JSON.includes(mediaType) && isWsDTOClass(clazz) && GroovyObject.class.isAssignableFrom(clazz);
    }

    /**
     * Converts a value.
     *
     * @param value the value
     * @param path  the objects that contain the value, an object inside itself is left out
     */
    private JsonNode toJson(Object value, Set<Object> path) throws IOException {
        if (value instanceof Date date) {
            return objectMapper.getNodeFactory().textNode(dateAdapter.marshal(date));
        }
        final Collection<?> elements = asCollection(value);
        if (elements != null) {
            final ArrayNode array = objectMapper.createArrayNode();
            for (Object element : elements) {
                if (element != null) {
                    array.add(toJson(element, path));
                }
            }
            return array;
        }
        if (value instanceof Map<?, ?> map) {
            final ObjectNode node = objectMapper.createObjectNode();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getValue() != null) {
                    node.set(String.valueOf(entry.getKey()), toJson(entry.getValue(), path));
                }
            }
            return node;
        }
        if (!isWsDTO(value)) {
            return objectMapper.valueToTree(value);
        }
        if (!path.add(value)) {
            return objectMapper.createObjectNode();
        }
        try {
            if (anyInGraph(value, GroovyObject.class::isInstance)) {
                final ObjectNode node = objectMapper.createObjectNode();
                addAll(node, getBeanProperties(value), path);
                addAll(node, getAddedProperties(value), path);
                return node;
            }
            final JsonNode node = toJsonOfPlatform(value);
            merge(value, node, path);
            return node;
        } finally {
            path.remove(value);
        }
    }

    private void addAll(ObjectNode node, Map<String, Object> properties, Set<Object> path) throws IOException {
        for (Map.Entry<String, Object> property : properties.entrySet()) {
            if (!node.has(property.getKey())) {
                node.set(property.getKey(), toJson(property.getValue(), path));
            }
        }
    }

    /**
     * Adds the properties of the extensions to the JSON that SAP Commerce made of the object, also to the objects inside.
     */
    private void merge(Object dto, JsonNode json, Set<Object> path) throws IOException {
        if (!(json instanceof ObjectNode node)) {
            return;
        }
        for (Map.Entry<String, Object> property : getBeanProperties(dto).entrySet()) {
            mergeValue(property.getValue(), node.get(property.getKey()), path);
        }
        addAll(node, getAddedProperties(dto), path);
    }

    private void mergeValue(Object value, JsonNode json, Set<Object> path) throws IOException {
        final Collection<?> elements = asCollection(value);
        if (elements != null && json instanceof ArrayNode array) {
            final List<?> written = elements.stream().filter(Objects::nonNull).toList();
            if (written.size() == array.size()) {
                for (int i = 0; i < written.size(); i++) {
                    mergeValue(written.get(i), array.get(i), path);
                }
            }
        } else if (isWsDTO(value) && path.add(value)) {
            try {
                merge(value, json, path);
            } finally {
                path.remove(value);
            }
        }
    }

    private JsonNode toJsonOfPlatform(Object dto) throws IOException {
        final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        final HttpHeaders headers = new HttpHeaders();
        jaxbConverter.write(dto, MediaType.APPLICATION_JSON, new HttpOutputMessage() {
            @Override
            @NonNull
            public OutputStream getBody() {
                return buffer;
            }

            @Override
            @NonNull
            public HttpHeaders getHeaders() {
                return headers;
            }
        });
        return objectMapper.readTree(buffer.toByteArray());
    }

    private boolean anyInGraph(Object value, Predicate<Object> condition) {
        return anyInGraph(value, condition, newIdentitySet());
    }

    private boolean anyInGraph(Object value, Predicate<Object> condition, Set<Object> visited) {
        final Collection<?> elements = value instanceof Map<?, ?> map ? map.values() : asCollection(value);
        if (elements != null) {
            return elements.stream().anyMatch(element -> anyInGraph(element, condition, visited));
        }
        return isWsDTO(value) && visited.add(value) && (condition.test(value)
                || getBeanProperties(value).values().stream().anyMatch(property -> anyInGraph(property, condition, visited)));
    }

    /**
     * Returns the elements of a collection or an array, or null if the value is something else.
     */
    private Collection<?> asCollection(Object value) {
        if (value instanceof Collection<?> collection) {
            return collection;
        }
        if (value == null || !value.getClass().isArray() || value instanceof byte[]) {
            return null;
        }
        final List<Object> elements = new ArrayList<>();
        for (int i = 0; i < Array.getLength(value); i++) {
            elements.add(Array.get(value, i));
        }
        return elements;
    }

    private Map<String, Object> getBeanProperties(Object dto) {
        final Map<String, Object> properties = new LinkedHashMap<>();
        for (PropertyDescriptor descriptor : getDescriptors(dto)) {
            if (descriptor.getReadMethod() != null && !IGNORED_PROPERTIES.contains(descriptor.getName())) {
                try {
                    putIfPresent(properties, descriptor.getName(), descriptor.getReadMethod().invoke(dto));
                } catch (ReflectiveOperationException e) {
                    LOG.debug("Cannot read property '{}' of {}", descriptor.getName(), dto.getClass(), e);
                }
            }
        }
        return properties;
    }

    /**
     * Returns the properties that are only in the meta class: those that an extension has added.
     */
    private Map<String, Object> getAddedProperties(Object dto) {
        final Map<String, Object> properties = new LinkedHashMap<>();
        final List<String> known = getDescriptors(dto).stream().map(PropertyDescriptor::getName).toList();
        for (MetaProperty property : GroovySystem.getMetaClassRegistry().getMetaClass(dto.getClass()).getProperties()) {
            final String name = property.getName();
            if (!IGNORED_PROPERTIES.contains(name) && !known.contains(name) && !Modifier.isStatic(property.getModifiers())) {
                try {
                    putIfPresent(properties, name, property.getProperty(dto));
                } catch (RuntimeException e) {
                    LOG.debug("Cannot read added property '{}' of {}", name, dto.getClass(), e);
                }
            }
        }
        return properties;
    }

    private List<PropertyDescriptor> getDescriptors(Object dto) {
        try {
            return List.of(Introspector.getBeanInfo(dto.getClass(), Object.class).getPropertyDescriptors());
        } catch (IntrospectionException e) {
            throw new HttpMessageNotWritableException("Cannot read the properties of " + dto.getClass(), e);
        }
    }

    private void putIfPresent(Map<String, Object> properties, String name, Object value) {
        if (value != null) {
            properties.put(name, value);
        }
    }

    private Set<Object> newIdentitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }
}
