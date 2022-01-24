/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.controller;

import com.sap.cx.boosters.easyrest.util.http.RequestHandler;
import com.sap.cx.boosters.easyrest.util.http.ResponseHandler;
import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.impl.DefaultEasyRestService.EasyRestPathMethod;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.core.MediaType;
import java.util.HashMap;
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

	private static final Logger LOG = LoggerFactory.getLogger(EasyRestController.class);
	
	@RequestMapping(value = "/**")
	@ResponseBody
	public ResponseEntity<String> process(
			@RequestBody (required=false) String body,
			final HttpServletRequest request) {
			
		String method = requestHandler.getMethod();
		String path = requestHandler.getPath();
		String contentType = requestHandler.getContentType();
		Map<String, String> parameters = requestHandler.getParameters();
		Map<String, String> requestHeaders = requestHandler.getHeaders();
		
		LOG.debug("[process] path:{}, content-type:{}, method:{}, parameterMap:{}, headers:{}, body:{}", path, contentType, method, parameters, requestHeaders, body);
		
		//check easyrest path
		Map<EasyRestPathMethod, Map<String, String>> easyRestMatchingMethods = easyRestService.getEasyRestsByPath(path);
		
		if (easyRestMatchingMethods.size() == 0)
		{
			LOG.debug("[process] Service not found");
			return new ResponseEntity<String>("Service not found", HttpStatus.NOT_FOUND);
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
		Map<String, Object> ctx = getEasyRestContext(body, path, parameters, requestHeaders, easyrest);

		LOG.debug("[process] Execute script");
        Map<String, Object> response = easyRestService.execute(easyrest.getScript(), ctx);
        return responseHandler.getResponse(easyrest, response);
	}

	private Map<String, Object> getEasyRestContext(String body, String path, Map<String, String> parameters, Map<String, String> requestHeaders, EasyRestModel easyrest) {
		Map<String, Object> ctx = new HashMap<String, Object>();
		ctx.put("path", path);
		ctx.put("parameters", parameters);
		//ctx.put("pathParameters", param);

		if (body != null && easyrest.getFormat().equals(RequestDataFormat.JSON))
		{
			JsonSlurper jsonSlurper = new JsonSlurper();
			ctx.put("body", jsonSlurper.parseText(body));
		}

		ctx.put("secret", easyrest.getSecret());
		ctx.put("headers", requestHeaders);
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
		
		return null;
	}
}
