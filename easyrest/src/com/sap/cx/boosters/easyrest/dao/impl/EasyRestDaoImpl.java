/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.dao.impl;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

import de.hybris.platform.servicelayer.exceptions.ModelNotFoundException;
import de.hybris.platform.servicelayer.internal.dao.AbstractItemDao;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.sap.cx.boosters.easyrest.dao.EasyRestDao;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;

/**
 *
 */
@Component("easyrestDao")
public class EasyRestDaoImpl extends AbstractItemDao implements EasyRestDao {

	private static final String FIND_ALL_EASY_REST_QUERY = "SELECT {" +
			EasyRestModel.PK + "} FROM {" + EasyRestModel._TYPECODE + "}";
	
	private static final String FIND_EASY_REST_BY_PATH_QUERY = "SELECT {" +
			EasyRestModel.PK + "} FROM {" + EasyRestModel._TYPECODE + "} WHERE {" + EasyRestModel.PATH
			+ "} = ?path";
	
	private static final String FIND_EASY_REST_BY_PATH_AND_METHOD_QUERY = "SELECT {" +
			EasyRestModel.PK + "} FROM {" + EasyRestModel._TYPECODE + "} WHERE {" + EasyRestModel.PATH
			+ "} = ?path AND {" + EasyRestModel.METHOD + "} = ?method";

	@Autowired
	private FlexibleSearchService flexibleSearchService;
	
	@Override
	public List<EasyRestModel> findAllEasyRests() {
		final FlexibleSearchQuery flexibleSearchQuery = new FlexibleSearchQuery(FIND_ALL_EASY_REST_QUERY);
		return flexibleSearchService.<EasyRestModel> search(flexibleSearchQuery).getResult();
	}	

	@Override
	public List<EasyRestModel> findEasyRestsByPath(final String path) {

		validateParameterNotNull(path, "Path must not be null");

		final Map<String, Object> queryParams = new HashMap<String, Object>();
		queryParams.put("path", path);

		final FlexibleSearchQuery flexibleSearchQuery = new FlexibleSearchQuery(
				FIND_EASY_REST_BY_PATH_QUERY, queryParams);
		
		return flexibleSearchService.<EasyRestModel> search(flexibleSearchQuery).getResult();
	}
	
	@Override
	public EasyRestModel findEasyRestByPathAndMethod(final String path, final String method) {

		validateParameterNotNull(path, "Path must not be null");
		validateParameterNotNull(method, "Method must not be null");

		final Map<String, Object> queryParams = new HashMap<String, Object>();
		queryParams.put("path", path);
		queryParams.put("method", method);

		final FlexibleSearchQuery flexibleSearchQuery = new FlexibleSearchQuery(
				FIND_EASY_REST_BY_PATH_AND_METHOD_QUERY, queryParams);
		
		try {
			return flexibleSearchService.searchUnique(flexibleSearchQuery);
		} catch (ModelNotFoundException mnfe)
		{
			return null;
		}
		
	}	

}
