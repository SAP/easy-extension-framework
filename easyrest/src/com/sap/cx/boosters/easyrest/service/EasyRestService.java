/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service;

import java.util.List;
import java.util.Map;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;

/**
 * Provides the service methods to retrieve the Easy Rest configurations from database, validating the body
 * and execution of easy rest
 */
public interface EasyRestService {

    /**
     * Retrieves the Easy Rest configurations by the path
     *
     * @param path of the service
     * @return the Easy Rests models from database matching the path provided
     */
    Map<EasyRestPathMethod, Map<String, String>> getEasyRestsByPath(String path);

    /**
     * Retrieves all easy rest models persisted in the database
     *
     * @return the list of easy rest models
     */
    List<EasyRestModel> getAllEasyRests();

    /**
     * Retrieves all easy rest models persisted in the database for the endpoint type
     *
     * @return the list of easy rest models for the endpoint type
     */
    List<EasyRestModel> getAllEasyRests(EndpointType endpointType);

    /**
     * Executes an easy rest service by a groovy script
     *
     * @param script the groovy script having execution code of the easy rest
     * @param ctx    the context of the easy rest service
     * @return the response for the easy rest service
     */
    EasyRestResponse executeByScript(String script, EasyRestContext ctx);

    /**
     * Executes an easy rest service by a spring bean
     *
     * @param spring the spring bean in application context having the execution code
     * @param ctx    the context of the easy rest service
     * @return the response for the easy rest service
     */
    EasyRestResponse executeBySpring(String spring, EasyRestContext ctx);

    /**
	 * Checks the body is a valid JSON object
     * @param body the string content of the body
     * @return true if the body is a valid JSON
     */
    boolean isValidJSON(String body);

    /**
	 * Check is the body is a valid XML
     * @param body the string content of the body
     * @return true if the body is a valid XML
     */
    boolean isValidXML(String body);


}
