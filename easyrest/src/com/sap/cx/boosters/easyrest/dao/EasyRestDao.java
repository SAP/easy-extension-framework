/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.dao;

import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.servicelayer.internal.dao.Dao;

import java.util.List;


/**
 *
 */
public interface EasyRestDao extends Dao {

	List<EasyRestModel> findAllEasyRests();

	List<EasyRestModel> findAllEasyRests(EndpointType endpointType);
	
	List<EasyRestModel> findEasyRestsByPath(String path);

	EasyRestModel findEasyRestByPathAndMethod(String path, HTTPMethods method);

}
