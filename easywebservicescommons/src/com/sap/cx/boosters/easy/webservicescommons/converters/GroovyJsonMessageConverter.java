package com.sap.cx.boosters.easy.webservicescommons.converters;

import groovy.json.JsonGenerator;
import org.codehaus.groovy.reflection.ClassInfo;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.AbstractHttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

public class GroovyJsonMessageConverter extends AbstractHttpMessageConverter<Object> {

    private JsonGenerator jsonParser;

    @PostConstruct
    public void init() {
        jsonParser = new JsonGenerator.Options().excludeNulls().build();
    }

    @Override
    protected boolean supports(Class<?> clazz) {
        var classInfo = ClassInfo.getClassInfo(clazz);
        if (classInfo == null) return false;
        var modifiedExpando = classInfo.getModifiedExpando();
        if (modifiedExpando == null) return false;
        var expandoProperties = modifiedExpando.getExpandoProperties();
        if (expandoProperties == null || expandoProperties.isEmpty()) return false;
        return true;
    }

    @Override
    public List<MediaType> getSupportedMediaTypes() {
        return List.of(MediaType.APPLICATION_JSON);
    }

    @Override
    protected Object readInternal(Class<?> clazz, HttpInputMessage inputMessage) throws IOException, HttpMessageNotReadableException {
        return null;
    }

    @Override
    protected void writeInternal(Object obj, HttpOutputMessage outputMessage) throws IOException, HttpMessageNotWritableException {
        // outputMessage.getBody().withWriter {w -> w.write(jsonParser.toJson(obj))}
        try (var pw = new PrintWriter(outputMessage.getBody())) {
            pw.println(jsonParser.toJson(obj));
        }
    }

}
