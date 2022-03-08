package com.sap.cx.boosters.easyrest.util.http;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.Part;
import java.io.IOException;
import java.io.Serializable;
import java.util.Collection;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

@Component
@RequestScope
public class RequestHandler implements Serializable {

    public String getMethod() {
        return getRequest().getMethod().toUpperCase().trim();
    }

    public String getPath() {
        String path = getRequest().getServletPath();
        if (path.startsWith("/"))
            path = path.substring(1);
        return path;
    }

    public String getContentType() {
        String contentType = getRequest().getContentType();
        if (getRequest().getContentType() != null)
            contentType = contentType.toLowerCase().trim();
        return contentType;
    }

    public Map<String, String> getParameters() {
        Map<String, String> parameters = new HashMap<String, String>();

        Map<String, String[]> parameterMap = getRequest().getParameterMap();
        for (var parameter : parameterMap.entrySet())
        {
            //For sake of simplicity in the Groovy script, let's consider we will have only one value
            //@TODO Convert to comma-separated ('value1', 'value2') when we have multiple values
            parameters.put(parameter.getKey(), parameter.getValue()[0]);
        }

        return parameters;
    }

    public Map<String, String> getHeaders() {

        Map<String, String> map = new HashMap<String, String>();

        Enumeration headerNames = getRequest().getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String key = (String) headerNames.nextElement();
            String value = getRequest().getHeader(key);
            map.put(key, value);
        }

        return map;
    }

    public Collection<Part> getParts() {
        Collection<Part> parts = null;
        try {
            parts = getRequest().getParts();
        } catch (IOException e) {
            e.printStackTrace();
        } catch (ServletException e) {
            e.printStackTrace();
        }
        return parts;
    }

    private HttpServletRequest getRequest() {
        return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
    }
}
