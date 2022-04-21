package com.sap.cx.boosters.easyrest.util.http;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.impl.DefaultEasyRestService;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.Part;
import java.io.IOException;
import java.util.Collection;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

public class EasyRestRequestHandler {
	
	@Autowired
	private EasyRestService easyRestService;
	
    private static final Logger LOG = LoggerFactory.getLogger(EasyRestRequestHandler.class);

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

    @SuppressWarnings("unchecked")
	public Map<String, String> getParameters() {
        Map<String, String> parameters = new HashMap<String, String>();

        Map<String, String[]> parameterMap = getRequest().getParameterMap();
        LOG.info("parameters :" + parameterMap.size());      
        
        for (var parameter : parameterMap.entrySet())
        {
        	LOG.info("parameter :" + parameter);
        	LOG.info("parameter value :" + parameter.getValue());
            //For sake of simplicity in the Groovy script, let's consider we will have only one value
            //@TODO Convert to comma-separated ('value1', 'value2') when we have multiple values
            parameters.put(parameter.getKey(), parameter.getValue()[0]);
        }

        //Add path parameters
        Map<String, String> pathParameters = (Map<String, String>) getRequest().getAttribute("EasyRestRequestHandlerPathParameters");
        if (pathParameters != null)
        	parameters.putAll(pathParameters);
        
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
    
    public String getBody() {
    	//We need to cache the value into the request as EasyRestServletRequestWrapper will flush the input stream at the first call. 
    	String body = (String) getRequest().getAttribute("EasyRestRequestHandlerBody");
    	if (body == null)
	    {    	
	    	EasyRestServletRequestWrapper wrapper = null;
			try {
				wrapper = new EasyRestServletRequestWrapper(getRequest());
			} catch (IOException e) {
				e.printStackTrace();
			}
			body = wrapper.getBody();
			getRequest().setAttribute("EasyRestRequestHandlerBody", body);
    	}
        return body;
    }   

    public Collection<Part> getParts() {
    	Collection<Part> parts = null;
    	String contentType = getContentType();
    	
    	//Check to avoid org.apache.tomcat.util.http.fileupload.impl.InvalidContentTypeException when calling getRequest().getParts() 
    	if (contentType != null && contentType.startsWith("multipart/form-data")) {        
	        try {
	            parts = getRequest().getParts();
	        } catch (IOException e) {
	            e.printStackTrace();
	        } catch (ServletException e) {
	            e.printStackTrace();
	        }
    	}
        return parts;
    }
    
    public Map<DefaultEasyRestService.EasyRestPathMethod, Map<String, String>> findEasyRestByPath() {
    	return easyRestService.getEasyRestsByPath(getPath());
    }
    	
    public EasyRestModel getEasyRest() {
    	//We cache the value into the request for better for performance 
    	EasyRestModel easyRest = (EasyRestModel) getRequest().getAttribute("EasyRestRequestHandlerEasyRest");
    	if (easyRest == null)
    	{  	
	    	Map<DefaultEasyRestService.EasyRestPathMethod, Map<String, String>> easyRests = findEasyRestByPath();
	    	
	        //Check Easy REST method
	        for (Map.Entry<DefaultEasyRestService.EasyRestPathMethod, Map<String, String>> easyRestMatchingMethod : easyRests.entrySet()) {
	            String localMethod = easyRestMatchingMethod.getKey().getMethod().toString();
	            LOG.debug("Easyrest method:{}", localMethod);
	
	            if (localMethod.equals(getMethod()))
	            {
	            	easyRest = easyRestMatchingMethod.getKey().getEasyRestModel();
	            	
	            	//Add Path Parameters
	            	LOG.debug("Add parameters: " + easyRestMatchingMethod.getValue());
	                getRequest().setAttribute("EasyRestRequestHandlerPathParameters", easyRestMatchingMethod.getValue());
	                break;
	            }
	        }
	
	        if (easyRest == null)
	        {
	            LOG.debug("Invalid method");
	        }	        
	        getRequest().setAttribute("EasyRestRequestHandlerEasyRest", easyRest);
    	}
        return easyRest;
    }    

    private HttpServletRequest getRequest() {
        return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
    }
}
