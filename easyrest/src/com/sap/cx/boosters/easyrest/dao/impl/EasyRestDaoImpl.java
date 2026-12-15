/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.dao.impl;

import com.sap.cx.boosters.easyrest.dao.EasyRestDao;
import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;

import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.servicelayer.exceptions.ModelNotFoundException;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;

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
        ItemModel.PK + FSQ_FROM_LITERAL + EasyRestModel._TYPECODE + "}";

    private static final String FIND_ALL_EASY_REST_BY_ENDPOINT_TYPE_QUERY = FSQ_SELECT_PREFIX +
        ItemModel.PK + FSQ_FROM_LITERAL + EasyRestModel._TYPECODE + FSQ_WHERE_LITERAL + EasyRestModel.TYPE
        + "} = ?type ";

    private static final String FIND_EASY_REST_BY_PATH_QUERY = FSQ_SELECT_PREFIX +
        ItemModel.PK + FSQ_FROM_LITERAL + EasyRestModel._TYPECODE + FSQ_WHERE_LITERAL + EasyRestModel.PATH
        + "} = ?path";

    private static final String FIND_EASY_REST_BY_PATH_AND_METHOD_QUERY = FSQ_SELECT_PREFIX +
        ItemModel.PK + FSQ_FROM_LITERAL + EasyRestModel._TYPECODE + FSQ_WHERE_LITERAL + EasyRestModel.PATH
        + "} = ?path AND {" + EasyRestModel.METHOD + "} = ?method";

    private final FlexibleSearchService flexibleSearchService;

    public EasyRestDaoImpl(FlexibleSearchService flexibleSearchService) {
        this.flexibleSearchService = flexibleSearchService;
    }

    @Override
    public List<EasyRestModel> findAllEasyRests() {
        return flexibleSearchService.<EasyRestModel>search(new FlexibleSearchQuery(FIND_ALL_EASY_REST_QUERY))
            .getResult();
    }

    @Override
    public List<EasyRestModel> findAllEasyRests(final EndpointType endpointType) {
        validateParameterNotNull(endpointType, "Endpoint type must not be null");
        return flexibleSearchService.<EasyRestModel>search(
                new FlexibleSearchQuery(FIND_ALL_EASY_REST_BY_ENDPOINT_TYPE_QUERY, Map.of("type", endpointType)))
            .getResult();
    }

    @Override
    public List<EasyRestModel> findEasyRestsByPath(final String path) {

        validateParameterNotNull(path, "Path must not be null");

        final Map<String, Object> queryParams = new HashMap<>();
        queryParams.put("path", path);

        return flexibleSearchService.<EasyRestModel>search(new FlexibleSearchQuery(
            FIND_EASY_REST_BY_PATH_QUERY, queryParams)).getResult();
    }

    @Override
    public EasyRestModel findEasyRestByPathAndMethod(final String path, final HTTPMethods method) {

        validateParameterNotNull(path, "Path must not be null");
        validateParameterNotNull(method, "Method must not be null");

        final Map<String, Object> queryParams = new HashMap<>();
        queryParams.put("path", path);
        queryParams.put("method", method);

        try {
            return flexibleSearchService.searchUnique(new FlexibleSearchQuery(
                FIND_EASY_REST_BY_PATH_AND_METHOD_QUERY, queryParams));
        } catch (ModelNotFoundException exception) {
            return null;
        }

    }

}
