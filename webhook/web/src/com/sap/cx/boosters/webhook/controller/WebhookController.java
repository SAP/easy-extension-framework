/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.webhook.controller;

import static com.sap.cx.boosters.webhook.util.ErrorMapper.INVALID_DATA_FORMAT;
import static com.sap.cx.boosters.webhook.util.ErrorMapper.INVALID_DATA_FORMAT_ERROR;

import javax.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.webhook.dto.ProcessResponseWsDTO;
import com.sap.cx.boosters.webhook.dto.WebhookResponse;
import com.sap.cx.boosters.webhook.facade.WebhookFacade;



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
	private WebhookFacade webhookFacade;

	private static final Logger LOG = LoggerFactory.getLogger(WebhookController.class);

	//Return a string received from Groovy.
	@RequestMapping(value = "/get/{path}", method = RequestMethod.GET)
	@ResponseStatus(value = HttpStatus.OK)
	public void receiveGet(@PathVariable final String path,
			@RequestParam final String requestBody) {

	    LOG.debug("Webhook request received by doGet(), parameter:{}", requestBody);

	    final ProcessResponseWsDTO responseDTO = prepareResponse(path, requestBody);

		//Parse the String into a JSON object.
		JsonNode jsonNode = null;
		try {
			jsonNode = validateJSON(requestBody);

		} catch (final JsonProcessingException e) {
			LOG.error("Error parsing JSON:{}", requestBody, e);


			final String responseString = "Error parsing JSON:" + requestBody;
		}

		//Invoke Facade, passing the path and JSON.
		webhookFacade.processRequest(path, requestBody, responseDTO);
	}


	//Generic method accepting GET, POST, PUT, PATCH and DELETE
	@RequestMapping(value = "/{path}",
			 produces = { "application/json" })
	@ResponseBody
	public ProcessResponseWsDTO processWebhook(@PathVariable("path") final String path,
			final HttpServletRequest request, @RequestParam final String requestBody) {

		final ProcessResponseWsDTO responseDTO;
		try {
			LOG.debug("Entering processWebhook(), path:{}, request:{}", path, requestBody);

			final String requestMethod = request.getMethod();
			LOG.debug("Request method:{}", requestMethod);

			responseDTO = prepareResponse(path, requestBody);

			//Parse the String into a JSON object.
			JsonNode jsonNode = null;
			try {
				jsonNode = validateJSON(requestBody);

			} catch (final JsonProcessingException e) {

				LOG.error("Error parsing JSON requestBody:{}", requestBody, e);
				responseDTO.setErrorCode(INVALID_DATA_FORMAT);
				responseDTO.setErrorMessage("Error parsing JSON requestBody:"
						+ requestBody + ", " + e.getMessage());
			}

			webhookFacade.processRequest(path, requestBody, responseDTO);

			return responseDTO;
		}
		finally {
			LOG.debug("Exiting processWebhook()");
		}
	}


	//Handles POST Requests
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
		try {
			jsonNode = validateJSON(requestBody);

		} catch (final JsonProcessingException e) {

			LOG.error("Error parsing JSON requestBody:{}", requestBody, e);
			responseDTO.setErrorCode(INVALID_DATA_FORMAT);
			responseDTO.setErrorMessage("Error parsing JSON requestBody:"
					+ requestBody + ", " + e.getMessage());
		}

		//Invoke Facade, passing the path and JSON.
		webhookFacade.processRequest(path, requestBody, responseDTO);

		responseDTO.setWebhookResponse(jsonNode == null? "Howdy!" :
				"Howdy, " + extractedData(jsonNode));

		return responseDTO;
	}


	/**
	 * Helper method to prepare response object.
	 */
	private ProcessResponseWsDTO prepareResponse(final String path, final String requestBody) {
		final ProcessResponseWsDTO responseDTO = new ProcessResponseWsDTO();
		responseDTO.setPath(path);
		responseDTO.setRequest(requestBody);
		return responseDTO;
	}


	/**
	 * Helper method to convert String to a JsonNode.
	 */
	private JsonNode validateJSON(final String requestBody) throws JsonProcessingException, JsonMappingException {
		JsonNode jsonNode;
		final ObjectMapper mapper = new ObjectMapper();
		jsonNode = mapper.readTree(requestBody);
		return jsonNode;
	}



	/* **************** TEST AREA **************** */


	/**
	 * Test method to convert an object to JDON String.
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


	/**
	 * Returns varying response status from the method.
	 */
	@RequestMapping(value = "/accept/{path}", method = RequestMethod.POST,
		produces = { "application/json" })
	@ResponseBody
	public ResponseEntity<Object> accept(@PathVariable("path") final String path,
			final HttpServletRequest request, @RequestParam final String data) {

		LOG.debug("Webhook accept(), path:{}, data:{}", path, data);

		ResponseEntity responseEntity = null;
		final WebhookResponse responseDTO = new WebhookResponse();
		final ProcessResponseWsDTO processResponseDTO = prepareResponse(path, data);

		try {

			final JsonNode jsonNode = validateJSON(data);

			final String requestMethod = request.getMethod();

			//Invoke Facade, passing the path and JSON.
			webhookFacade.processRequest(path, data, processResponseDTO);

			responseDTO.setHttpHeader(HttpStatus.OK.toString());
			responseDTO.setResponseData(convertResponseToJSON(processResponseDTO));

			responseEntity = new ResponseEntity(responseDTO, HttpStatus.OK);

		} catch (final JsonProcessingException jpe) {
			final StringBuilder errMessage = new StringBuilder("Error parsing JSON,")
					.append(INVALID_DATA_FORMAT_ERROR).append(", ")
					.append(data).append(", Exception:").append(jpe.getMessage());

			LOG.error(errMessage.toString(), jpe);
			responseEntity = new ResponseEntity<String>(errMessage.toString(),
					HttpStatus.BAD_REQUEST);

		} finally {
			LOG.debug("Exiting accept(), responseEntity:{}", responseEntity);
			return responseEntity;
		}
	}


	/**
	 * Helper method for testing.
	 */
	private String extractedData(final JsonNode jsonNode) {

		final StringBuilder extractedData = new StringBuilder();
		extractedData.append(jsonNode.at("/FirstName").asText()).append(" ");
		extractedData.append(jsonNode.at("/LastName").asText());
		LOG.warn("extractedData:" + extractedData);
		return extractedData.toString();
	}






}
