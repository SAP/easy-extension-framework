/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service;

import java.util.List;
import java.util.Map;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.impl.DefaultEasyRestService.EasyRestPathMethod;


public interface EasyRestService {

	Map<EasyRestPathMethod, Map<String, String>> getEasyRestsByPath(String path);
	List<EasyRestModel> getAllEasyRests();

	EasyRestResponse executeByScript(String script, EasyRestContext ctx);
	EasyRestResponse executeBySpring(String spring, EasyRestContext ctx);	
	
	public boolean isValidJSON(String body);
	public boolean isValidXML(String body);
	
	
}
