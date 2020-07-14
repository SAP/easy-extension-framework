/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.webhook.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.webhook.dto.ProcessRequestWsDTO;
import com.sap.cx.boosters.webhook.dto.ProcessResponseWsDTO;
import com.sap.cx.boosters.webhook.dto.RequestWsDTO;
import com.sap.cx.boosters.webhook.dto.ResponseWsDTO;
import com.sap.cx.boosters.webhook.service.WebhookService;



/**
 * Define multiple POST methods:
 * 1] Accepts the generic path /webhook with String parameter
 * 2] Accepts the generic path with JSON Object parameter
 * 3] Generic one that accepts PathVariable for further processing by the
 * Groovy script.
 *
 */

@Controller
public class WebhookController {


	@Autowired
	private WebhookService webhookService;

	private static final Logger LOG = LoggerFactory.getLogger(WebhookController.class);

	private static final int PARSE_ERROR = -1;


	@RequestMapping(value = "/myget", method = RequestMethod.GET)
	@ResponseStatus(value = HttpStatus.OK)
	public void doGet(@RequestParam final String requestBody) {

	    LOG.debug("Webhook request received by doGet(), parameter:{}", requestBody);
	    System.out.println("Received:" + requestBody);
	}


	@Secured({ "ROLE_CUSTOMERGROUP", "ROLE_GUEST",
	    "ROLE_CUSTOMERMANAGERGROUP", "ROLE_TRUSTED_CLIENT" })
	@RequestMapping(value = "/", method = RequestMethod.POST,
		consumes = { "application/json" }, produces = {
		"application/json" })
	@ResponseBody
	@ResponseStatus(value = HttpStatus.OK)
	public ResponseWsDTO doPost(@RequestBody final RequestWsDTO request) {

	    LOG.debug("Webhook request received, parameter:{}", request);
		 System.out.println("WebhookController.doPost() received:" + request);
	    final ResponseWsDTO responseDTO = new ResponseWsDTO();
	    responseDTO.setWebhookResponse("Howdy, " + request.getWebhookPayload());
	    return responseDTO;
	}


	@Secured({ "ROLE_CUSTOMERGROUP", "ROLE_GUEST",
	    "ROLE_CUSTOMERMANAGERGROUP", "ROLE_TRUSTED_CLIENT" })
	@RequestMapping(value = "/process/{path}", method = RequestMethod.POST,
		consumes = { "application/json" }, produces = {
		"application/json" })
	@ResponseBody
	@ResponseStatus(value = HttpStatus.OK)
	public ProcessResponseWsDTO process(@PathVariable("path") final String path,
			@RequestBody final ProcessRequestWsDTO request) {

	    LOG.debug("Webhook process(), path:{}", path);
	    LOG.debug("Webhook process(), requestWsDTO:{}", request);
		 System.out.println("Webhook process(), path:" + path);
		 System.out.println("Webhook process(), requestWsDTO:" + request);

	    final ProcessResponseWsDTO responseDTO = new ProcessResponseWsDTO();
	    responseDTO.setWebhookResponse("Howdy, " + request.getRequest());
	    responseDTO.setPath(path);
	    responseDTO.setRequest(request.toString());

	    return responseDTO;
	}


	@Secured({ "ROLE_CUSTOMERGROUP", "ROLE_GUEST",
		"ROLE_CUSTOMERMANAGERGROUP", "ROLE_TRUSTED_CLIENT" })
	@RequestMapping(value = "/processString/{path}", method = RequestMethod.POST,
	produces = { "application/json" })
	@ResponseBody
	@ResponseStatus(value = HttpStatus.OK)
	public ProcessResponseWsDTO processString(@PathVariable("path") final String path,
			@RequestParam final String requestBody) {


		LOG.debug("Webhook process(), path:{}", path);
		LOG.debug("Webhook process(), requestBody:{}", requestBody);
		System.out.println("Webhook process(), path:" + path);
		System.out.println("Webhook process(), requestBody:" + requestBody);

		final ProcessResponseWsDTO responseDTO = new ProcessResponseWsDTO();
		responseDTO.setPath(path);
		responseDTO.setRequest(requestBody);

		//Parse the String into a JSON object.
		final ObjectMapper mapper = new ObjectMapper();
		JsonNode jsonNode = null;
		try {
			jsonNode = mapper.readTree(requestBody);

			//Invoke Service, passing the path and JSON.
			webhookService.processRequest(path, jsonNode, responseDTO);

		} catch (final JsonProcessingException e) {

			LOG.error("Error parsing JSON requestBody:{}", requestBody, e);
			System.err.println("Error parsing JSON requestBody:" + requestBody
					+ "," + e.getMessage());
			e.printStackTrace();
			responseDTO.setErrorCode(PARSE_ERROR);
			responseDTO.setErrorMessage("Error parsing JSON requestBody:"
					+ requestBody + ", " + e.getMessage());
		}

		responseDTO.setWebhookResponse(jsonNode == null? "Howdy!" :
				"Howdy, " + jsonNode.asText());

		return responseDTO;
	}




}
