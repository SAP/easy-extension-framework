/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.webhook.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.webhook.model.WebhookModel;
import  com.sap.cx.boosters.webhook.enums.RequestDataFormat;
import com.sap.cx.boosters.webhook.service.WebhookService;


@Controller
public class WebhookController {
	
	@Autowired
	private WebhookService webhookService;

	private static final Logger LOG = LoggerFactory.getLogger(WebhookController.class);
	
	@RequestMapping(value = "/{path}")
	@ResponseBody
	public ResponseEntity<String> process(
			@PathVariable("path") final String path, 
			@RequestBody (required=false) String body,
			final HttpServletRequest request) {

		String method = request.getMethod().toUpperCase().trim();
		Map<String, String[]> parameterMap = request.getParameterMap();
		String contentType = request.getContentType();
		if (request.getContentType() != null)
			contentType = contentType.toLowerCase().trim();
			
		
		LOG.debug("[process] path:{}, content-type:{}, method:{}, parameterMap:{}, body:{}", path, contentType, method, parameterMap, body);
		
		//Check webhook path
		List<WebhookModel> webhooks = webhookService.getWebhooksByPath(path);
		
		if (webhooks.size() == 0)
		{
			return new ResponseEntity<String>("Webhook not found",
					HttpStatus.NOT_FOUND);
		}
		
		//Check webhook method
		WebhookModel webhook = null;		
		for (WebhookModel localWebhook : webhooks) {
			String localMethod = localWebhook.getMethod().toString();
			LOG.debug("[process] webhook method:{}", localMethod);
			
            if (localMethod.equals(method))
            {
            	webhook = localWebhook;
            	break;
            }
        }
		
		if (webhook == null)
		{
			return new ResponseEntity<String>("Invalid method",
					HttpStatus.NOT_FOUND);
		}
		
		//Check secure
		if (webhook.isSSL() && !request.isSecure())
			return new ResponseEntity<String>("Should be secured", HttpStatus.BAD_REQUEST);
		
		//Execute GET
		if (method.equals(RequestMethod.GET.name()))
			return doGet(webhook, parameterMap);
		//Execute POST
		if (method.equals(RequestMethod.POST.name()))
			return doPost(webhook, contentType, body);
		
		return null;
	}
	
	public ResponseEntity<String> doGet(WebhookModel webhookModel, Map<String, String[]> parameterMap)
	{
		Map<String, Object> ctx = new HashMap<String, Object>();
        ctx.put("parameters", parameterMap);
        Map<String, Object> response = webhookService.execute(webhookModel.getScript(), ctx);
		return new ResponseEntity<String>((String) response.get("body"), HttpStatus.valueOf((Integer) response.get("responseCode")));
	}
	
	public ResponseEntity<String> doPost(WebhookModel webhookModel, String contentType, String body)
	{
		//Check format
		RequestDataFormat format = webhookModel.getFormat();
		if (format.equals(RequestDataFormat.JSON))
		{
			if (!contentType.equals("application/json"))
				return new ResponseEntity<String>("Invalid content type", HttpStatus.BAD_REQUEST);
						
			//check JSON format
			if (!isValidJSON(body))
				return new ResponseEntity<String>("Invalid JSON body format", HttpStatus.BAD_REQUEST);
			
			Map<String, Object> ctx = new HashMap<String, Object>();
	        ctx.put("body", convertToJSON(body));
	        Map<String, Object> response = webhookService.execute(webhookModel.getScript(), ctx);
			return new ResponseEntity<String>((String) response.get("body"), HttpStatus.valueOf((Integer) response.get("responseCode")));
		}
		else if (format.equals(RequestDataFormat.FORM))
		{
			if (!contentType.equals("application/x-www-form-urlencoded"))
				return new ResponseEntity<String>("Invalid content type", HttpStatus.BAD_REQUEST); 
			
			return new ResponseEntity<String>("FORM request data format not implemented yet", HttpStatus.BAD_REQUEST);
		}
		
		return null;
	}
	
	public boolean isValidJSON(String body)
	{
		ObjectMapper mapper = new ObjectMapper();
	    try {	    	
	    	mapper.readTree(body);
	    } catch(JsonProcessingException e){
	    	return false;
	    } catch (IOException e) {
	    	return false;
		}	    
		return true;
	}
	
	public JsonNode convertToJSON(String body)
	{
		ObjectMapper mapper = new ObjectMapper();
		JsonNode jsonBody = null;
	    try {	    	
	    	jsonBody = mapper.readTree(body);
	    } catch(JsonProcessingException e){
	    	return null;
	    } catch (IOException e) {
	    	return null;
		}	    
		return jsonBody;
	}	

}
