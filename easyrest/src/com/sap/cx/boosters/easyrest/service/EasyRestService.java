/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service;

import java.util.List;
import java.util.Map;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.impl.DefaultEasyRestService.EasyRestPathMethod;


public interface EasyRestService {

	Map<EasyRestPathMethod, Map<String, String>> getEasyRestsByPath(String path);
	List<EasyRestModel> getAllEasyRests();

	Map<String, Object> executeByScript(String script, Map<String, Object> ctx);
	Map<String, Object> executeBySpring(String spring, Map<String, Object> ctx);	
	
	public boolean isValidJSON(String body);
	public boolean isValidXML(String body);
	
	
}
