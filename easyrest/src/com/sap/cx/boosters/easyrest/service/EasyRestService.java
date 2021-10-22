/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service;

import java.util.List;
import java.util.Map;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;


public interface EasyRestService {

	EasyRestModel getEasyRestByPathAndMethod(String path, String method);
	List<EasyRestModel> getEasyRestsByPath(String path);
	List<EasyRestModel> getAllEasyRests();

	Map<String, Object> execute(String script, Map<String, Object> ctx);
	
	public boolean isValidJSON(String body);
	public boolean isValidXML(String body);
	
}
