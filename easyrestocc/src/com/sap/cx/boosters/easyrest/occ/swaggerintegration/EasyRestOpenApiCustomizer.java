/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.occ.swaggerintegration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.EasyRestServiceFilter;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.core.customizers.OpenApiCustomizer;

import java.util.Collections;
import java.util.List;

/**
 * {@link OpenApiCustomizer} implementation that generates EasyRest operations.
 */
public class EasyRestOpenApiCustomizer implements OpenApiCustomizer {

    private static final Logger LOGGER = LoggerFactory.getLogger(EasyRestOpenApiCustomizer.class);

    public static final String PATH_PREFIX = "/";

    private final EasyRestService easyRestService;

    private final EasyRestServiceFilter easyRestServiceFilter;

    private final ObjectMapper objectMapper = Json.mapper();

    public EasyRestOpenApiCustomizer(EasyRestService easyRestService, EasyRestServiceFilter easyRestServiceFilter) {
        this.easyRestService = easyRestService;
        this.easyRestServiceFilter = easyRestServiceFilter;
    }

    protected EasyRestService getEasyRestService() {
        return easyRestService;
    }

    protected EasyRestServiceFilter getEasyRestServiceFilter() {
        return easyRestServiceFilter;
    }

    @Override
    public void customise(final OpenAPI openApi) {
        final List<EasyRestModel> easyRests = getEasyRestService().getAllEasyRests().stream() //
                .filter(easyRest -> easyRestServiceFilter.test(easyRest.getType())) //
                .toList();

        Paths paths = openApi.getPaths();
        if (paths == null) {
            paths = new Paths();
            openApi.setPaths(paths);
        }

        //Add EasyRest paths
        for (EasyRestModel easyRest : easyRests) {
            final PathItem pathItem = new PathItem();
            // Avoid double leading slash if path already starts with /
            final String servicePath = easyRest.getPath().startsWith("/")
                    ? easyRest.getPath()
                    : PATH_PREFIX + easyRest.getPath();
            paths.addPathItem(servicePath, pathItem);
            final Operation operation = new Operation() //
                    .operationId(easyRest.getPath()) //
                    .summary(easyRest.getSwaggerSummary()) //
                    .description(easyRest.getSwaggerDescription());
            if (easyRest.getEasyRestGroup() != null) {
                operation.setTags(Collections.singletonList(easyRest.getEasyRestGroup().getName()));
            }
            if (StringUtils.isNotEmpty((easyRest.getSwaggerParameters()))) {
                try {
                    final List<Parameter> parameters = objectMapper.readValue(easyRest.getSwaggerParameters(), objectMapper.getTypeFactory().constructCollectionType(List.class, Parameter.class));
                    parameters.forEach(operation::addParametersItem);
                } catch (JsonProcessingException e) {
                    LOGGER.warn("Could not read parameters", e);
                }
            }
            if (StringUtils.isNotEmpty(easyRest.getSwaggerResponses())) {
                try {
                    final ApiResponses responses = objectMapper.readValue(easyRest.getSwaggerResponses(), ApiResponses.class);
                    operation.setResponses(responses);
                } catch (JsonProcessingException e) {
                    LOGGER.warn("Could not read responses", e);
                }
            }
            if (StringUtils.isNotEmpty(easyRest.getSwaggerRequestBody())) {
                try {
                    final RequestBody requestBody = objectMapper.readValue(easyRest.getSwaggerRequestBody(), RequestBody.class);
                    operation.setRequestBody(requestBody);
                } catch (JsonProcessingException e) {
                    LOGGER.warn("Could not read request body", e);
                }
            }
            switch (easyRest.getMethod()) {
                case GET -> pathItem.get(operation);
                case PUT -> pathItem.put(operation);
                case POST -> pathItem.post(operation);
                case PATCH -> pathItem.patch(operation);
                case DELETE -> pathItem.delete(operation);
                default -> LOGGER.warn("Unsupported HTTP method {} for EasyRest service {}", easyRest.getMethod(), easyRest.getName());
            }
        }
    }

}