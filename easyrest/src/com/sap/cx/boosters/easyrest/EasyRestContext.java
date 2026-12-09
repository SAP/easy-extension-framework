/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import org.apache.commons.collections4.MapUtils;

import jakarta.servlet.http.Part;
import java.util.Map;
import java.util.Collection;
import java.util.TreeMap;
import java.util.HashMap;
import java.util.Objects;

public class EasyRestContext {

    private String path;

    private String secret;

    private String script;

    private String springBean;

    private Map<String, String> parameters;

    private Map<String, String[]> parametersValues;

    private Map<String, String> pathParameters;

    private Map<String, String> requestHeaders;

    private Object body;

    private Map<String, Object> response;

    private Collection<Part> parts;

    private EasyRestModel easyRest;

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public String getScript() {
        return script;
    }

    public void setScript(String script) {
        this.script = script;
    }

    public String getSpringBean() {
        return springBean;
    }

    public void setSpringBean(String springBean) {
        this.springBean = springBean;
    }

    public Map<String, String> getParameters() {
        return parameters == null ? new TreeMap<>() : new TreeMap<>(parameters);
    }

    public void setParameters(Map<String, String> parameters) {
        this.parameters = parameters;
    }

    public Map<String, String[]> getParametersValues() {
        return parametersValues == null ? new TreeMap<>() : new TreeMap<>(parametersValues);
    }

    public void setParametersValues(Map<String, String[]> parametersValues) {
        this.parametersValues = parametersValues;
    }

    public Map<String, String> getPathParameters() {
        return pathParameters;
    }

    public void setPathParameters(Map<String, String> pathParameters) {
        this.pathParameters = pathParameters;
    }

    public Map<String, String> getRequestHeaders() {
        return requestHeaders;
    }

    public void setRequestHeaders(Map<String, String> requestHeaders) {
        this.requestHeaders = requestHeaders;
    }

    public Object getBody() {
        return body;
    }

    public void setBody(Object body) {
        this.body = body;
    }

    public Map<String, Object> getResponse() {
        return response;
    }

    public void setResponse(Map<String, Object> response) {
        this.response = response;
    }

    public Collection<Part> getParts() {
        return parts;
    }

    public void setParts(Collection<Part> parts) {
        this.parts = parts;
    }

    public EasyRestModel getEasyRest() {
        return easyRest;
    }

    public void setEasyRest(EasyRestModel easyRest) {
        this.easyRest = easyRest;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("path", path);
        ctx.put("parameters", parameters);
        ctx.put("parametersValues", parametersValues);
        ctx.put("pathParameters", pathParameters);
        ctx.put("body", body);
        ctx.put("springBean", springBean);
        ctx.put("script", script);
        ctx.put("secret", secret);
        ctx.put("headers", requestHeaders);
        ctx.put("files", parts);
        ctx.put("response", response);
        return ctx;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o){
            return true;
        }
        if (o == null || getClass() != o.getClass()){
            return false;
        }
        EasyRestContext that = (EasyRestContext) o;
        return Objects.equals(path, that.path)
                && Objects.equals(springBean, that.springBean)
                && Objects.equals(script, that.script)
                && MapUtils.emptyIfNull(parameters).entrySet().stream().allMatch(e -> Objects.equals(e.getValue(),
                MapUtils.emptyIfNull(that.parameters).get(e.getKey())))
                && MapUtils.emptyIfNull(pathParameters).entrySet().stream().allMatch(e -> Objects.equals(e.getValue(),
                MapUtils.emptyIfNull(that.pathParameters).get(e.getKey())))
                && Objects.equals(body, that.body)
                && Objects.equals(easyRest, that.easyRest);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path, springBean, script, parameters, pathParameters, body, easyRest);
    }

    @Override
    public String toString() {
        return toMap().toString();
    }


}
