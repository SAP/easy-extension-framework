package com.sap.cx.boosters.easyrest;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import groovy.json.JsonSlurper;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class EasyRestContext {

    private String path;

    private String secret;

    private String script;
    
    private String springBean;    

    private Map<String, String> parameters;

    private Map<String, String> requestHeaders;

    private Object requestBody;

    private Map<String, Object> response;

    private EasyRestModel easyRest;

    public EasyRestContext() {
    }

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
        return new TreeMap<>(parameters);
    }

    public void setParameters(Map<String, String> parameters) {
        this.parameters = parameters;
    }

    public Map<String, String> getRequestHeaders() {
        return requestHeaders;
    }

    public void setRequestHeaders(Map<String, String> requestHeaders) {
        this.requestHeaders = requestHeaders;
    }

    public Object getBody() {
        return requestBody;
    }

    public void setBody(Object body) {
        this.requestBody = body;
    }

    public Map<String, Object> getResponse() {
        return response;
    }

    public void setResponse(Map<String, Object> response) {
        this.response = response;
    }

    public EasyRestModel getEasyRest() {
        return easyRest;
    }

    public void setEasyRest(EasyRestModel easyRest) {
        this.easyRest = easyRest;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> ctx = new HashMap<String, Object>();
        ctx.put("path", path);
        ctx.put("parameters", parameters);

        if (requestBody != null) {
            JsonSlurper jsonSlurper = new JsonSlurper();
            ctx.put("body", jsonSlurper.parseText(requestBody.toString()));
        }

        ctx.put("script", script);
        ctx.put("secret", secret);
        ctx.put("headers", requestHeaders);
        ctx.put("response", response);
        return ctx;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EasyRestContext that = (EasyRestContext) o;
        return path.equals(that.path)
                && script.equals(that.script)
                && parameters.equals(that.parameters)
                && easyRest.equals(that.easyRest);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path, script, parameters, easyRest);
    }
    
    @Override
    public String toString() {
        return toMap().toString();
    }    
}
