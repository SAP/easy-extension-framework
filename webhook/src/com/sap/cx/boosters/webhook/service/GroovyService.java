/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.service;

import com.fasterxml.jackson.databind.JsonNode;


/**
 * Executes Groovy script.
 */
public interface GroovyService {

	public Object executeGroovy(String script, String[] args);
}
