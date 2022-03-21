/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.controller;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.security.EasyrestCSRFTokenValidator;
import com.sap.cx.boosters.easyrest.util.http.RequestHandler;
import com.sap.cx.boosters.easyrest.util.http.ResponseHandler;
import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.impl.DefaultEasyRestService.EasyRestPathMethod;
import com.sap.cx.boosters.easyrest.util.http.RequestHandler;
import com.sap.cx.boosters.easyrest.util.http.ResponseHandler;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import groovy.json.JsonSlurper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import javax.ws.rs.core.MediaType;
import java.util.Collection;
import java.util.Map;


@Controller
public class EasyRestController {
	
	@Autowired
	private EasyRestService easyRestService;

	@Autowired
	private ConfigurationService configurationService;

	@Autowired
	private RequestHandler requestHandler;

	@Autowired
	private ResponseHandler responseHandler;

	@Autowired
	private EasyrestCSRFTokenValidator csrfTokenValidator;

	private static final Logger LOG = LoggerFactory.getLogger(EasyRestController.class);

	@CrossOrigin
	@RequestMapping(value = "/**")
	@ResponseBody
	public ResponseEntity process(
			@RequestBody (required=false) String body,
			final HttpServletRequest request) {

		String method = requestHandler.getMethod();
		String path = requestHandler.getPath();
		String contentType = requestHandler.getContentType();
		Map<String, String> parameters = requestHandler.getParameters();
		Map<String, String> requestHeaders = requestHandler.getHeaders();
		Collection<Part> parts = null;
				
		if (contentType != null && contentType.startsWith("multipart/form-data")) {
			parts = requestHandler.getParts();
		}
		LOG.debug("[process] path:{}, content-type:{}, method:{}, parameterMap:{}, headers:{}, parts: {}, body:{}", path, contentType, method, parameters, requestHeaders, parts, body);
		
		//check easyrest path
		Map<EasyRestPathMethod, Map<String, String>> easyRestMatchingMethods = easyRestService.getEasyRestsByPath(path);
		
		if (easyRestMatchingMethods.size() == 0)
		{
			LOG.debug("[process] Service not found");
			return new ResponseEntity<String>("Service not found for " + path, HttpStatus.NOT_FOUND);
		}
		
		//Check easyrest method
		EasyRestModel easyrest = null;
		for (Map.Entry<EasyRestPathMethod, Map<String, String>> easyRestMatchingMethod : easyRestMatchingMethods.entrySet()) {		
			String localMethod = easyRestMatchingMethod.getKey().getMethod().toString();
			LOG.debug("[process] easyrest method:{}", localMethod);
			
            if (localMethod.equals(method))
            {
            	easyrest = easyRestMatchingMethod.getKey().getEasyRestModel();
            	parameters.putAll(easyRestMatchingMethod.getValue());
            	break;
            }
        }
		
		if (easyrest == null)
		{
			LOG.debug("[process] Invalid method");
			return new ResponseEntity<String>("Invalid method", HttpStatus.NOT_FOUND);
		}
		HttpServletResponse httpResponse = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getResponse();

		if (easyrest.isCSRF() && !isCSRFTokenValidForRequest(request, httpResponse)) {
			LOG.debug("Checking CSRF token for this request at {}", easyrest.getName());
			return new ResponseEntity<String>("Invalid CSRF token", HttpStatus.FORBIDDEN);
		}
		
		//check secure
		if (easyrest.isSSL() && !request.isSecure())
		{
			LOG.debug("[process] Should be secured");
			return new ResponseEntity<String>("Should be secured", HttpStatus.BAD_REQUEST);
		}
			
		//check oauth
		//TODO - This last authentication check should happen in a filter instead of controller
		AuthenticationMethod authenticationMethod = easyrest.getAuthenticationMethod();
		if (!authenticationMethod.equals(authenticationMethod.NONE))
		{
			Authentication auth = SecurityContextHolder.getContext().getAuthentication();
			if (auth==null || !auth.isAuthenticated())
			{
				LOG.debug("[process] Not authenticated");
				return new ResponseEntity<String>("Not authenticated", HttpStatus.UNAUTHORIZED);
			}
						
			//We should put the ROLE as an attribute of EASYREST item and check the roles 
			/*if (!(request.isUserInRole("ROLE_EASYREST")
					|| request.isUserInRole("ROLE_ADMINGROUP")
					|| request.isUserInRole("ROLE_CUSTOMERGROUP")
					))
			{
				LOG.debug("[process] Authorities: {}", auth.getAuthorities());
				LOG.debug("[process] User roles not authorized");
				return new ResponseEntity<String>("User missing ROLE_EASYREST role", HttpStatus.UNAUTHORIZED);
			}*/
		}
		
		//check request format
		ResponseEntity<String> responseError = checkRequestFormat(easyrest, contentType, method, body);
		if (responseError != null)
			return responseError;
		
		//execute Groovy
		final EasyRestContext ctx = buildContext(body, path, parameters, requestHeaders, parts, easyrest);

		EasyRestResponse response;
        String springBean = easyrest.getSpringBean();
        
        if (springBean != null && !springBean.equals(""))
        {
        	response = easyRestService.executeBySpring(easyrest.getSpringBean(), ctx);
        }
        else
        {
        	response = easyRestService.executeByScript(easyrest.getScript(), ctx);
        }
		return responseHandler.getResponse(easyrest, response);       
	}

	private boolean isCSRFTokenValidForRequest(HttpServletRequest request, HttpServletResponse response) {
		Boolean valid = csrfTokenValidator.validate(request, response);
		LOG.debug("CSRF token validation returned with {}", valid);
		return valid;
	}

	private EasyRestContext buildContext(String body, String path, Map<String, String> parameters, Map<String, String> requestHeaders, Collection<Part> parts, EasyRestModel easyrest) {
		EasyRestContext ctx = new EasyRestContext();
		
		ctx.setPath(path);
		ctx.setParameters(parameters);

		if (body != null && easyrest.getFormat().equals(RequestDataFormat.JSON))
        {
        	JsonSlurper jsonSlurper = new JsonSlurper();
        	ctx.setBody(jsonSlurper.parseText(body));
        }
			
		ctx.setRequestHeaders(requestHeaders);
		ctx.setSecret(easyrest.getSecret());
		ctx.setSpringBean(easyrest.getSpringBean());
		ctx.setScript(easyrest.getScript());
		ctx.setEasyRest(easyrest);
		ctx.setParts(parts);
		return ctx;
	}

	public ResponseEntity<String> checkRequestFormat(EasyRestModel easyrest, String contentType, String method, String body)
	{
		if (contentType == null || contentType.isEmpty())
			return null;			
		
		//Ignore if this is not “create” or “update” operations
		if (!(method.equals(HttpMethod.POST.toString()) || method.equals(HttpMethod.PUT.toString()) ||  method.equals(HttpMethod.PATCH.toString())))
		{
			
			return null;
		}
		
		//check format
		RequestDataFormat format = easyrest.getFormat();
		if (format.equals(RequestDataFormat.JSON))
		{
			if (!contentType.startsWith(MediaType.APPLICATION_JSON))
			{
				LOG.debug("[process] Invalid content type");
				return new ResponseEntity<String>("Invalid content type", HttpStatus.BAD_REQUEST);
			}
						
			//check JSON format
			if (!easyRestService.isValidJSON(body))
			{
				LOG.debug("[process] Invalid JSON format");
				return new ResponseEntity<String>("Invalid JSON format", HttpStatus.BAD_REQUEST);
			}
					
		}
		else if (format.equals(RequestDataFormat.XML))
		{
			if (!contentType.startsWith(MediaType.APPLICATION_XML))
			{
				LOG.debug("[process] Invalid content type");
				return new ResponseEntity<String>("Invalid content type", HttpStatus.BAD_REQUEST);
			}
			
			if (!easyRestService.isValidXML(body))
			{
				LOG.debug("[process] Invalid XML format");
				return new ResponseEntity<String>("Invalid XML format", HttpStatus.BAD_REQUEST);
			}
		}		
		else if (format.equals(RequestDataFormat.FORM))
		{
			if (!contentType.startsWith(MediaType.APPLICATION_FORM_URLENCODED))
			{
				LOG.debug("[process] Invalid content type");
				return new ResponseEntity<String>("Invalid content type", HttpStatus.BAD_REQUEST);
			}
		}

		else if (format.equals(RequestDataFormat.MULTIPART))
		{
			if (!contentType.startsWith(MediaType.MULTIPART_FORM_DATA))
			{
				LOG.debug("[process] Invalid content type");
				return new ResponseEntity<String>("Invalid content type", HttpStatus.BAD_REQUEST);
			}
		}
		
		return null;
	}
}
