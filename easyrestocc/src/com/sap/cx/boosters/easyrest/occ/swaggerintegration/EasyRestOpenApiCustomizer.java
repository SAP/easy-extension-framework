/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.occ.swaggerintegration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.EasyRestServiceFilter;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.core.customizers.OpenApiCustomizer;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * {@link OpenApiCustomizer} implementation that generates EasyRest operations and injects
 * security scheme definitions for all authentication methods supported by the Easy Extension Framework.
 */
public class EasyRestOpenApiCustomizer implements OpenApiCustomizer {

    private static final Logger LOGGER = LoggerFactory.getLogger(EasyRestOpenApiCustomizer.class);

    public static final String PATH_PREFIX = "/";

    static final String SCHEME_OAUTH2_CLIENT_CREDENTIALS = "oauth2_client_credentials";
    static final String SCHEME_OAUTH2_AUTHORIZATION_CODE = "oauth2_authorization_code";
    static final String SCHEME_API_KEY = "api_key_auth";
    static final String SCHEME_JWT = "jwt_auth";
    static final String SCHEME_BASIC_AUTH = "basic_auth";

    private final EasyRestService easyRestService;

    private final EasyRestServiceFilter easyRestServiceFilter;

    private final ObjectMapper objectMapper = Json.mapper();

    private String tokenUrl = "";
    private String authorizationUrl = "";

    public EasyRestOpenApiCustomizer(EasyRestService easyRestService, EasyRestServiceFilter easyRestServiceFilter) {
        this.easyRestService = easyRestService;
        this.easyRestServiceFilter = easyRestServiceFilter;
    }

    public void setTokenUrl(final String tokenUrl) {
        this.tokenUrl = tokenUrl != null ? tokenUrl : "";
    }

    public void setAuthorizationUrl(final String authorizationUrl) {
        this.authorizationUrl = authorizationUrl != null ? authorizationUrl : "";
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

        addSecuritySchemes(openApi);

        Paths paths = openApi.getPaths();
        if (paths == null) {
            paths = new Paths();
            openApi.setPaths(paths);
        }

        //Add EasyRest paths
        for (EasyRestModel easyRest : easyRests) {
            // Avoid double leading slash if path already starts with /
            final String servicePath = easyRest.getPath().startsWith("/")
                    ? easyRest.getPath()
                    : PATH_PREFIX + easyRest.getPath();
            // Reuse an existing PathItem so that multiple endpoints sharing the same path
            // but using different HTTP methods are not merged/overwritten (issue #44)
            PathItem pathItem = paths.get(servicePath);
            if (pathItem == null) {
                pathItem = new PathItem();
                paths.addPathItem(servicePath, pathItem);
            }
            final Operation operation = new Operation() //
                    .operationId(easyRest.getMethod().name().toLowerCase() + "_" + easyRest.getPath()) //
                    .summary(easyRest.getSwaggerSummary()) //
                    .description(easyRest.getSwaggerDescription());
            if (easyRest.getEasyRestGroup() != null) {
                operation.setTags(Collections.singletonList(easyRest.getEasyRestGroup().getName()));
            }
            final List<SecurityRequirement> securityRequirements = buildSecurityRequirements(easyRest.getAuthenticationMethod());
            if (!securityRequirements.isEmpty()) {
                operation.setSecurity(securityRequirements);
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

    /**
     * Returns the per-operation security requirements for the given authentication method.
     * Returns an empty list for {@link AuthenticationMethod#NONE} or {@code null}.
     */
    protected List<SecurityRequirement> buildSecurityRequirements(final AuthenticationMethod authenticationMethod) {
        if (authenticationMethod == null || authenticationMethod == AuthenticationMethod.NONE) {
            return List.of();
        }
        return switch (authenticationMethod) {
            case OAUTH -> List.of(
                    new SecurityRequirement().addList(SCHEME_OAUTH2_AUTHORIZATION_CODE, "basic"),
                    new SecurityRequirement().addList(SCHEME_OAUTH2_CLIENT_CREDENTIALS, "extended")
            );
            case API_KEY -> List.of(new SecurityRequirement().addList(SCHEME_API_KEY));
            case JWT -> List.of(new SecurityRequirement().addList(SCHEME_JWT));
            case BASIC_AUTH -> List.of(new SecurityRequirement().addList(SCHEME_BASIC_AUTH));
            default -> List.of();
        };
    }

    /**
     * Populates {@code components/securitySchemes} with all security schemes supported
     * by the Easy Extension Framework, so that Swagger UI can offer authentication for every scheme.
     */
    protected void addSecuritySchemes(final OpenAPI openApi) {
        Components components = openApi.getComponents();
        if (components == null) {
            components = new Components();
            openApi.setComponents(components);
        }

        final Map<String, SecurityScheme> existingSchemes = components.getSecuritySchemes();
        // Only add our schemes; do not overwrite schemes already set by the platform
        if (existingSchemes != null
                && existingSchemes.containsKey(SCHEME_OAUTH2_CLIENT_CREDENTIALS)
                && existingSchemes.containsKey(SCHEME_OAUTH2_AUTHORIZATION_CODE)
                && existingSchemes.containsKey(SCHEME_API_KEY)
                && existingSchemes.containsKey(SCHEME_JWT)
                && existingSchemes.containsKey(SCHEME_BASIC_AUTH)) {
            return;
        }

        final Scopes extendedScope = new Scopes().addString("extended", "");
        final Scopes basicScope = new Scopes().addString("basic", "");

        components.addSecuritySchemes(SCHEME_OAUTH2_CLIENT_CREDENTIALS,
                new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .description("OAuth2 Client Credentials flow")
                        .flows(new OAuthFlows().clientCredentials(
                                new OAuthFlow().tokenUrl(tokenUrl).scopes(extendedScope)
                        ))
        );

        components.addSecuritySchemes(SCHEME_OAUTH2_AUTHORIZATION_CODE,
                new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .description("OAuth2 Authorization Code flow")
                        .flows(new OAuthFlows().authorizationCode(
                                new OAuthFlow()
                                        .authorizationUrl(authorizationUrl)
                                        .tokenUrl(tokenUrl)
                                        .scopes(basicScope)
                        ))
        );

        components.addSecuritySchemes(SCHEME_API_KEY,
                new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .description("API Key Authentication")
                        .in(SecurityScheme.In.HEADER)
                        .name("x-api-key")
        );

        components.addSecuritySchemes(SCHEME_JWT,
                new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .description("JWT Bearer token Authentication")
                        .scheme("bearer")
                        .bearerFormat("JWT")
        );

        components.addSecuritySchemes(SCHEME_BASIC_AUTH,
                new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .description("HTTP Basic Authentication")
                        .scheme("basic")
        );
    }
}
