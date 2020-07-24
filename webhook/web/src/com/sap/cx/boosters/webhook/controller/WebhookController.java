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
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.webhook.dto.ProcessRequestWsDTO;
import com.sap.cx.boosters.webhook.dto.ProcessResponseWsDTO;
import com.sap.cx.boosters.webhook.dto.RequestWsDTO;
import com.sap.cx.boosters.webhook.dto.ResponseWsDTO;
import com.sap.cx.boosters.webhook.facade.WebhookFacade;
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

	@Autowired
	private WebhookFacade webhookFacade;

	private static final Logger LOG = LoggerFactory.getLogger(WebhookController.class);

	private static final int PARSE_ERROR = 1;


	@RequestMapping(value = "/myget", method = RequestMethod.GET)
	@ResponseStatus(value = HttpStatus.OK)
	public void doGet(@RequestParam final String requestBody) {

	    LOG.debug("Webhook request received by doGet(), parameter:{}", requestBody);
	    System.out.println("Received:" + requestBody);
	}




	@RequestMapping(value = "/get/{path}", method = RequestMethod.GET)
	@ResponseStatus(value = HttpStatus.OK)
	public void receiveGet(@PathVariable final String path,
			@RequestParam final String requestBody) {

	    LOG.debug("Webhook request received by doGet(), parameter:{}", requestBody);
	    System.out.println("Received:" + requestBody);

	    final ProcessResponseWsDTO responseDTO = prepareResponse(path, requestBody);

		//Parse the String into a JSON object.
		JsonNode jsonNode = null;
		try {
			jsonNode = validateJSON(requestBody);

		} catch (final JsonProcessingException e) {

			LOG.error("Error parsing JSON:{}", requestBody, e);
			//System.err.println("Error parsing JSON requestBody:" + requestBody
			//		+ "," + e.getMessage());

			final String responseString = "Error parsing JSON:" + requestBody;
			//return responseString;
		}

		//Invoke Facade, passing the path and JSON.
		//webhookService.processRequest(path, jsonNode, responseDTO);
		webhookFacade.processRequest(path, requestBody, responseDTO);

		responseDTO.setWebhookResponse(jsonNode == null? "Howdy!" :
			"Howdy, " + jsonNode.asText());

		final String responseString = convertResponseToJSON(responseDTO);
		System.out.println("ResponseString:" + responseString);

		//return responseString;
	}


	/**
	 * This method services https://<server:port>/webhook/ webhook URL. This may
	 * be used internally by the Webhook extension. Detailed implementation to
	 * be added.
	 *
	 * @param RequestWsDTO:
	 *
	 */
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


		LOG.debug("Webhook processString(), path:{}", path);
		LOG.debug("Webhook processString(), requestBody:{}", requestBody);

		final ProcessResponseWsDTO responseDTO = prepareResponse(path, requestBody);

		//Parse the String into a JSON object.
		JsonNode jsonNode = null;
		//String testString = "\"{ 'FirstName' : 'Ankur', 'LastName' : 'Palkar' }\"";
		try {
			jsonNode = validateJSON(requestBody);

		} catch (final JsonProcessingException e) {

			LOG.error("Error parsing JSON requestBody:{}", requestBody, e);
			responseDTO.setErrorCode(PARSE_ERROR);
			responseDTO.setErrorMessage("Error parsing JSON requestBody:"
					+ requestBody + ", " + e.getMessage());
		}

		//Invoke Facade, passing the path and JSON.
		//webhookFacade.processRequest(path, jsonNode, responseDTO);
		webhookFacade.processRequest(path, requestBody, responseDTO);

		responseDTO.setWebhookResponse(jsonNode == null? "Howdy!" :
				"Howdy, " + extractedData(jsonNode));

		return responseDTO;
	}


	/**
	 *
	 */
	private String extractedData(final JsonNode jsonNode) {

		final StringBuilder extractedData = new StringBuilder();
		extractedData.append(jsonNode.at("/FirstName").asText()).append(" ");
		extractedData.append(jsonNode.at("/LastName").asText());
		LOG.warn("extractedData:" + extractedData);
		return extractedData.toString();
	}


	@Secured({ "ROLE_CUSTOMERGROUP", "ROLE_GUEST",
	    "ROLE_CUSTOMERMANAGERGROUP", "ROLE_TRUSTED_CLIENT" })
	@RequestMapping(value = "/accept/{path}", method = RequestMethod.POST,
		produces = { "application/json" })
	@ResponseBody
	@ResponseStatus(value = HttpStatus.OK)
	public ProcessResponseWsDTO accept(@PathVariable("path") final String path,
			@RequestParam final String data) {

	    LOG.debug("Webhook accept(), path:{}", path);
	    LOG.debug("Webhook accept(), requestWsDTO:{}", data);
		 System.out.println("Webhook accept(), path:" + path);
		 System.out.println("Webhook accept(), requestWsDTO:" + data);
		 System.err.println("Webhook accept(), path:" + path);
		 System.err.println("Webhook accept(), requestWsDTO:" + data);

	    final ProcessResponseWsDTO responseDTO = new ProcessResponseWsDTO();
//	    responseDTO.setWebhookResponse("Howdy, " + data.getRequest());
	    responseDTO.setPath(path);
		 responseDTO.setRequest(data);

	    return responseDTO;
	}


	/**
	 *
	 */
	private ProcessResponseWsDTO prepareResponse(final String path, final String requestBody) {
		final ProcessResponseWsDTO responseDTO = new ProcessResponseWsDTO();
		responseDTO.setPath(path);
		responseDTO.setRequest(requestBody);
		return responseDTO;
	}


	/**
	 * Convert String to a JsonNode.
	 */
	private JsonNode validateJSON(final String requestBody) throws JsonProcessingException, JsonMappingException {
		JsonNode jsonNode;
		final ObjectMapper mapper = new ObjectMapper();
		jsonNode = mapper.readTree(requestBody);
		return jsonNode;
	}


	/**
	 *
	 */
	private String convertResponseToJSON(final ProcessResponseWsDTO responseDTO) {

		if (null == responseDTO) {
			throw new IllegalArgumentException("ProcessResponseWsDTO cannnot be null!");
		}

		String responseString = null;

		final ObjectMapper mapper = new ObjectMapper();

		try {
			responseString = mapper.writeValueAsString(responseDTO);
		}
		catch (final JsonProcessingException jpe) {
			LOG.error("Error converting response object {} to String:{}", responseDTO, jpe);
			jpe.printStackTrace();
		}

		return responseString;
	}






}
