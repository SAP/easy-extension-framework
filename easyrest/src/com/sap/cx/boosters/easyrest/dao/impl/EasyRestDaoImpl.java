/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.dao.impl;

import com.sap.cx.boosters.easyrest.dao.EasyRestDao;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.servicelayer.exceptions.ModelNotFoundException;
import de.hybris.platform.servicelayer.internal.dao.AbstractItemDao;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

/**
 *
 */
@Component("easyrestDao")
public class EasyRestDaoImpl implements EasyRestDao {

	private static final String FSQ_SELECT_PREFIX = "SELECT {";

	private static final String FSQ_FROM_LITERAL = "} FROM {";

	private static final String FSQ_WHERE_LITERAL = "} WHERE {";

	private static final String FIND_ALL_EASY_REST_QUERY = FSQ_SELECT_PREFIX +
			EasyRestModel.PK + FSQ_FROM_LITERAL + EasyRestModel._TYPECODE + "}";
	
	private static final String FIND_EASY_REST_BY_PATH_QUERY = FSQ_SELECT_PREFIX +
			EasyRestModel.PK + FSQ_FROM_LITERAL + EasyRestModel._TYPECODE + FSQ_WHERE_LITERAL + EasyRestModel.PATH
			+ "} = ?path";
	
	private static final String FIND_EASY_REST_BY_PATH_AND_METHOD_QUERY = FSQ_SELECT_PREFIX +
			EasyRestModel.PK + FSQ_FROM_LITERAL + EasyRestModel._TYPECODE + FSQ_WHERE_LITERAL + EasyRestModel.PATH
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

		final Map<String, Object> queryParams = new HashMap<>();
		queryParams.put("path", path);

		final FlexibleSearchQuery flexibleSearchQuery = new FlexibleSearchQuery(
				FIND_EASY_REST_BY_PATH_QUERY, queryParams);
		
		return flexibleSearchService.<EasyRestModel> search(flexibleSearchQuery).getResult();
	}
	
	@Override
	public EasyRestModel findEasyRestByPathAndMethod(final String path, final String method) {

		validateParameterNotNull(path, "Path must not be null");
		validateParameterNotNull(method, "Method must not be null");

		final Map<String, Object> queryParams = new HashMap<>();
		queryParams.put("path", path);
		queryParams.put("method", method);

		final FlexibleSearchQuery flexibleSearchQuery = new FlexibleSearchQuery(
				FIND_EASY_REST_BY_PATH_AND_METHOD_QUERY, queryParams);
		
		try {
			return flexibleSearchService.searchUnique(flexibleSearchQuery);
		} catch (ModelNotFoundException exception)
		{
			return null;
		}
		
	}	

}
