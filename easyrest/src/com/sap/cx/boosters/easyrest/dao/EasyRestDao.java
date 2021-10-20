/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.dao;

import de.hybris.platform.servicelayer.internal.dao.Dao;

import java.util.List;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;


/**
 *
 */
public interface EasyRestDao extends Dao {

	List<EasyRestModel> findAllEasyRests();
	
	List<EasyRestModel> findEasyRestsByPath(String path);

	EasyRestModel findEasyRestByPathAndMethod(String path, String method);

}
