/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.occ.swaggerintegration;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.EasyRestServiceFilter;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import org.springdoc.core.customizers.OpenApiCustomiser;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * OpenApiCustomiser implementation that generates EasyRest operations.
 */
public class EasyRestOpenApiCustomizer implements OpenApiCustomiser {

    private final EasyRestService easyRestService;

    private final EasyRestServiceFilter easyRestServiceFilter;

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
                .collect(Collectors.toList());
        Paths paths = openApi.getPaths();
        for (EasyRestModel easyRest : easyRests) {
            final PathItem pathItem = new PathItem();
            paths.addPathItem("/" + easyRest.getPath(), pathItem);
            final Operation operation = new Operation() //
                    .operationId(easyRest.getPath()) //
                    .summary(easyRest.getSwaggerSummary()) //
                    .description(easyRest.getSwaggerDescription());
            if (easyRest.getEasyRestGroup() != null) {
                operation.setTags(Collections.singletonList(easyRest.getEasyRestGroup().getName()));
            }
            switch (easyRest.getMethod()) {
                case GET:
                    pathItem.get(operation);
                    break;
                case PUT:
                    pathItem.put(operation);
                    break;
                case POST:
                    pathItem.post(operation);
                    break;
                case PATCH:
                    pathItem.patch(operation);
                    break;
                case DELETE:
                    pathItem.delete(operation);
                    break;
            }

        }
    }

}