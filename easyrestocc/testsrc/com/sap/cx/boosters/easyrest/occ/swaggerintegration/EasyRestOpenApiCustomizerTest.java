/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.swaggerintegration;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.EasyRestServiceFilter;
import de.hybris.bootstrap.annotations.UnitTest;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyRestOpenApiCustomizer}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("EasyRestOpenApiCustomizer Unit Tests")
class EasyRestOpenApiCustomizerTest {

    private EasyRestOpenApiCustomizer customizer;

    @Mock private EasyRestService easyRestService;
    @Mock private EasyRestServiceFilter easyRestServiceFilter;

    @BeforeEach
    void setUp() {
        customizer = new EasyRestOpenApiCustomizer(easyRestService, easyRestServiceFilter);
        lenient().when(easyRestServiceFilter.test(any())).thenReturn(true);
    }

    // ── Null / empty paths ────────────────────────────────────────────────────

    // The platform only runs a test class that has a test outside of the nested classes
    @Test
    @DisplayName("null paths on OpenAPI → Paths object is created")
    void nullPaths_createsPathsObject() {
        when(easyRestService.getAllEasyRests()).thenReturn(List.of());
        final OpenAPI openApi = new OpenAPI(); // paths are null by default

        customizer.customise(openApi);

        assertNotNull(openApi.getPaths(), "Paths should be initialised even when null");
    }

    @Nested
    @DisplayName("Paths initialisation")
    class PathsInitialisation {

        @Test
        @DisplayName("empty service list → paths remain empty")
        void noServices_pathsRemainEmpty() {
            when(easyRestService.getAllEasyRests()).thenReturn(List.of());
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            assertTrue(openApi.getPaths().isEmpty(),
                    "No paths should be added for empty service list");
        }
    }

    // ── HTTP method routing (parameterised) ───────────────────────────────────

    @Nested
    @DisplayName("HTTP method registration")
    class HttpMethodRegistration {

        @ParameterizedTest(name = "[{index}] {0} → correct operation slot is populated")
        @MethodSource("methodScenarios")
        @DisplayName("each HTTP method should populate its dedicated operation slot on the PathItem")
        void customise_registersCorrectOperationSlot(
                HTTPMethods method, String path,
                java.util.function.Function<PathItem, io.swagger.v3.oas.models.Operation> getter,
                String description) {

            when(easyRestService.getAllEasyRests())
                    .thenReturn(List.of(buildModel("test", path, method)));
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            final PathItem pathItem = openApi.getPaths().get(path);
            assertNotNull(pathItem, "PathItem must be created for path " + path);
            assertNotNull(getter.apply(pathItem), description);
        }

        static Stream<Arguments> methodScenarios() {
            return Stream.of(
                    Arguments.of(HTTPMethods.GET,    "/easy/products",  (java.util.function.Function<PathItem, io.swagger.v3.oas.models.Operation>) PathItem::getGet,    "GET operation should be registered"),
                    Arguments.of(HTTPMethods.POST,   "/easy/orders",    (java.util.function.Function<PathItem, io.swagger.v3.oas.models.Operation>) PathItem::getPost,   "POST operation should be registered"),
                    Arguments.of(HTTPMethods.PUT,    "/easy/items",     (java.util.function.Function<PathItem, io.swagger.v3.oas.models.Operation>) PathItem::getPut,    "PUT operation should be registered"),
                    Arguments.of(HTTPMethods.DELETE, "/easy/items/1",   (java.util.function.Function<PathItem, io.swagger.v3.oas.models.Operation>) PathItem::getDelete, "DELETE operation should be registered"),
                    Arguments.of(HTTPMethods.PATCH,  "/easy/items/2",   (java.util.function.Function<PathItem, io.swagger.v3.oas.models.Operation>) PathItem::getPatch,  "PATCH operation should be registered")
            );
        }

        @Test
        @DisplayName("two endpoints on the same path with different HTTP methods are both registered (issue #44)")
        void samePath_differentMethods_bothRegistered() {
            when(easyRestService.getAllEasyRests()).thenReturn(List.of(
                    buildModel("getItems",  "/easy/items", HTTPMethods.GET),
                    buildModel("postItems", "/easy/items", HTTPMethods.POST)
            ));
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            final PathItem pathItem = openApi.getPaths().get("/easy/items");
            assertNotNull(pathItem, "PathItem must exist for /easy/items");
            assertNotNull(pathItem.getGet(),  "GET operation must be registered");
            assertNotNull(pathItem.getPost(), "POST operation must be registered");
        }

        @Test
        @DisplayName("GET model should not populate the POST slot")
        void getMethod_doesNotRegisterPost() {
            when(easyRestService.getAllEasyRests())
                    .thenReturn(List.of(buildModel("testGet", "/easy/products", HTTPMethods.GET)));
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            assertNull(openApi.getPaths().get("/easy/products").getPost(),
                    "POST should not be set for a GET model");
        }
    }

    // ── Path normalisation ────────────────────────────────────────────────────

    @Nested
    @DisplayName("Path normalisation")
    class PathNormalisation {

        @Test
        @DisplayName("path with leading slash → no double-slash produced")
        void pathWithLeadingSlash_doesNotProduceDoubleSlash() {
            when(easyRestService.getAllEasyRests())
                    .thenReturn(List.of(buildModel("testSlash", "/easy/catalog", HTTPMethods.GET)));
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            assertNotNull(openApi.getPaths().get("/easy/catalog"),
                    "Should find path /easy/catalog");
            assertNull(openApi.getPaths().get("//easy/catalog"),
                    "Should not create double-slash path");
        }

        @Test
        @DisplayName("path without leading slash → prefix '/' is added")
        void pathWithoutLeadingSlash_prefixAdded() {
            when(easyRestService.getAllEasyRests())
                    .thenReturn(List.of(buildModel("testNoSlash", "easy/catalog", HTTPMethods.GET)));
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            assertNotNull(openApi.getPaths().get("/easy/catalog"),
                    "Should find path /easy/catalog");
        }
    }

    // ── Filter ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Service filter")
    class ServiceFilter {

        @Test
        @DisplayName("filter returning false → service is excluded from paths")
        void filteredOutService_notAddedToPaths() {
            when(easyRestService.getAllEasyRests())
                    .thenReturn(List.of(buildModel("occOnly", "/easy/occOnly", HTTPMethods.GET)));
            when(easyRestServiceFilter.test(any())).thenReturn(false);
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            assertNull(openApi.getPaths().get("/easy/occOnly"),
                    "Filtered service should not appear in paths");
        }
    }

    // ── Operation metadata ────────────────────────────────────────────────────

    @Nested
    @DisplayName("Operation metadata")
    class OperationMetadata {

        @Test
        @DisplayName("swaggerSummary and swaggerDescription are propagated to the operation")
        void summaryAndDescription_setOnOperation() {
            final EasyRestModel model = buildModel("testSummary", "/easy/summary", HTTPMethods.GET);
            model.setSwaggerSummary("My Summary");
            model.setSwaggerDescription("My Description");
            when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            final PathItem pathItem = openApi.getPaths().get("/easy/summary");
            assertNotNull(pathItem);
            assertEquals("My Summary",     pathItem.getGet().getSummary());
            assertEquals("My Description", pathItem.getGet().getDescription());
        }

        @Test
        @DisplayName("valid swaggerParameters JSON → parameters added to operation")
        void validSwaggerParameters_addsParametersToOperation() {
            final EasyRestModel model = buildModel("testParams", "/easy/params", HTTPMethods.GET);
            model.setSwaggerParameters("[{\"name\":\"q\",\"in\":\"query\",\"required\":false}]");
            when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            final PathItem pathItem = openApi.getPaths().get("/easy/params");
            assertNotNull(pathItem);
            assertNotNull(pathItem.getGet().getParameters(), "Parameters should be added");
            assertFalse(pathItem.getGet().getParameters().isEmpty());
        }

        @Test
        @DisplayName("invalid swaggerParameters JSON → warning logged, no exception thrown")
        void invalidSwaggerParameters_doesNotThrow() {
            final EasyRestModel model = buildModel("testBadParams", "/easy/bad-params", HTTPMethods.GET);
            model.setSwaggerParameters("{invalid-json}");
            when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));
            final OpenAPI openApi = openApiWithPaths();

            assertDoesNotThrow(() -> customizer.customise(openApi),
                    "Invalid JSON parameters should be silently warned, not thrown");

            assertNotNull(openApi.getPaths().get("/easy/bad-params"));
        }
    }

    // ── Security schemes ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("Security schemes")
    class SecuritySchemes {

        @Test
        @DisplayName("customise always adds all 5 security schemes to components")
        void customise_addsAllSecuritySchemes() {
            when(easyRestService.getAllEasyRests()).thenReturn(List.of());
            final OpenAPI openApi = new OpenAPI();

            customizer.customise(openApi);

            assertNotNull(openApi.getComponents(), "Components should be created");
            final Map<String, SecurityScheme> schemes = openApi.getComponents().getSecuritySchemes();
            assertNotNull(schemes);
            assertTrue(schemes.containsKey(EasyRestOpenApiCustomizer.SCHEME_OAUTH2_CLIENT_CREDENTIALS));
            assertTrue(schemes.containsKey(EasyRestOpenApiCustomizer.SCHEME_OAUTH2_AUTHORIZATION_CODE));
            assertTrue(schemes.containsKey(EasyRestOpenApiCustomizer.SCHEME_API_KEY));
            assertTrue(schemes.containsKey(EasyRestOpenApiCustomizer.SCHEME_JWT));
            assertTrue(schemes.containsKey(EasyRestOpenApiCustomizer.SCHEME_BASIC_AUTH));
        }

        @Test
        @DisplayName("oauth2_client_credentials scheme has correct type and flow")
        void oauth2ClientCredentials_hasCorrectTypeAndFlow() {
            when(easyRestService.getAllEasyRests()).thenReturn(List.of());
            customizer.setTokenUrl("https://example.com/oauth/token");
            final OpenAPI openApi = new OpenAPI();

            customizer.customise(openApi);

            final SecurityScheme scheme = openApi.getComponents().getSecuritySchemes()
                    .get(EasyRestOpenApiCustomizer.SCHEME_OAUTH2_CLIENT_CREDENTIALS);
            assertEquals(SecurityScheme.Type.OAUTH2, scheme.getType());
            assertNotNull(scheme.getFlows().getClientCredentials());
            assertEquals("https://example.com/oauth/token",
                    scheme.getFlows().getClientCredentials().getTokenUrl());
        }

        @Test
        @DisplayName("api_key_auth scheme has correct type, location and header name")
        void apiKeyScheme_hasCorrectConfig() {
            when(easyRestService.getAllEasyRests()).thenReturn(List.of());
            final OpenAPI openApi = new OpenAPI();

            customizer.customise(openApi);

            final SecurityScheme scheme = openApi.getComponents().getSecuritySchemes()
                    .get(EasyRestOpenApiCustomizer.SCHEME_API_KEY);
            assertEquals(SecurityScheme.Type.APIKEY, scheme.getType());
            assertEquals(SecurityScheme.In.HEADER, scheme.getIn());
            assertEquals("x-api-key", scheme.getName());
        }

        @Test
        @DisplayName("jwt_auth scheme is of type HTTP with bearer scheme")
        void jwtScheme_isBearerHttp() {
            when(easyRestService.getAllEasyRests()).thenReturn(List.of());
            final OpenAPI openApi = new OpenAPI();

            customizer.customise(openApi);

            final SecurityScheme scheme = openApi.getComponents().getSecuritySchemes()
                    .get(EasyRestOpenApiCustomizer.SCHEME_JWT);
            assertEquals(SecurityScheme.Type.HTTP, scheme.getType());
            assertEquals("bearer", scheme.getScheme());
        }

        @Test
        @DisplayName("basic_auth scheme is of type HTTP with basic scheme")
        void basicAuthScheme_isBasicHttp() {
            when(easyRestService.getAllEasyRests()).thenReturn(List.of());
            final OpenAPI openApi = new OpenAPI();

            customizer.customise(openApi);

            final SecurityScheme scheme = openApi.getComponents().getSecuritySchemes()
                    .get(EasyRestOpenApiCustomizer.SCHEME_BASIC_AUTH);
            assertEquals(SecurityScheme.Type.HTTP, scheme.getType());
            assertEquals("basic", scheme.getScheme());
        }

        @Test
        @DisplayName("existing schemes are preserved; no duplicate injection")
        void existingSchemesPreserved_whenAllPresent() {
            when(easyRestService.getAllEasyRests()).thenReturn(List.of());
            final OpenAPI openApi = new OpenAPI();
            // Run once to populate schemes
            customizer.customise(openApi);
            final SecurityScheme original = openApi.getComponents().getSecuritySchemes()
                    .get(EasyRestOpenApiCustomizer.SCHEME_API_KEY);

            // Run again — should not overwrite
            customizer.customise(openApi);
            final SecurityScheme after = openApi.getComponents().getSecuritySchemes()
                    .get(EasyRestOpenApiCustomizer.SCHEME_API_KEY);

            assertSame(original, after, "Existing scheme should not be replaced on second customise call");
        }
    }

    // ── Per-operation security requirements ───────────────────────────────────

    @Nested
    @DisplayName("Per-operation security requirements")
    class PerOperationSecurity {

        @Test
        @DisplayName("NONE auth method → operation has no security requirement")
        void noneAuthMethod_noSecurityOnOperation() {
            final EasyRestModel model = buildModelWithAuth("/easy/open", HTTPMethods.GET, AuthenticationMethod.NONE);
            when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            final List<SecurityRequirement> security = openApi.getPaths().get("/easy/open").getGet().getSecurity();
            assertTrue(security == null || security.isEmpty(), "NONE should produce no security requirement");
        }

        @ParameterizedTest(name = "[{index}] {0} → security list contains scheme {1}")
        @MethodSource("authMethodScenarios")
        @DisplayName("auth method maps to correct security scheme name on operation")
        void authMethod_mapsToCorrectScheme(AuthenticationMethod authMethod, String expectedScheme) {
            final EasyRestModel model = buildModelWithAuth("/easy/secured", HTTPMethods.GET, authMethod);
            when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            final List<SecurityRequirement> security = openApi.getPaths().get("/easy/secured").getGet().getSecurity();
            assertNotNull(security, "Security requirements must not be null for auth method " + authMethod);
            assertFalse(security.isEmpty(), "Security requirements must not be empty for auth method " + authMethod);
            final boolean hasScheme = security.stream().anyMatch(req -> req.containsKey(expectedScheme));
            assertTrue(hasScheme, "Expected scheme '" + expectedScheme + "' for auth method " + authMethod);
        }

        static Stream<Arguments> authMethodScenarios() {
            return Stream.of(
                    Arguments.of(AuthenticationMethod.API_KEY,   EasyRestOpenApiCustomizer.SCHEME_API_KEY),
                    Arguments.of(AuthenticationMethod.JWT,        EasyRestOpenApiCustomizer.SCHEME_JWT),
                    Arguments.of(AuthenticationMethod.BASIC_AUTH, EasyRestOpenApiCustomizer.SCHEME_BASIC_AUTH),
                    Arguments.of(AuthenticationMethod.OAUTH,      EasyRestOpenApiCustomizer.SCHEME_OAUTH2_AUTHORIZATION_CODE)
            );
        }

        @Test
        @DisplayName("OAUTH auth → operation has both OAuth2 flows as alternatives")
        void oauthAuthMethod_hasBothFlows() {
            final EasyRestModel model = buildModelWithAuth("/easy/oauth", HTTPMethods.GET, AuthenticationMethod.OAUTH);
            when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));
            final OpenAPI openApi = openApiWithPaths();

            customizer.customise(openApi);

            final List<SecurityRequirement> security = openApi.getPaths().get("/easy/oauth").getGet().getSecurity();
            assertNotNull(security);
            assertEquals(2, security.size(), "OAUTH should produce two alternative security requirements");
            final boolean hasAuthCode = security.stream().anyMatch(req -> req.containsKey(EasyRestOpenApiCustomizer.SCHEME_OAUTH2_AUTHORIZATION_CODE));
            final boolean hasClientCreds = security.stream().anyMatch(req -> req.containsKey(EasyRestOpenApiCustomizer.SCHEME_OAUTH2_CLIENT_CREDENTIALS));
            assertTrue(hasAuthCode, "OAUTH should include authorization_code scheme");
            assertTrue(hasClientCreds, "OAUTH should include client_credentials scheme");
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static OpenAPI openApiWithPaths() {
        final OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());
        return openApi;
    }

    private static EasyRestModel buildModel(String name, String path, HTTPMethods method) {
        final EasyRestModel model = new EasyRestModel();
        model.setName(name);
        model.setPath(path);
        model.setMethod(method);
        model.setType(EndpointType.EASY_REST_OCC);
        return model;
    }

    private static EasyRestModel buildModelWithAuth(String path, HTTPMethods method, AuthenticationMethod authMethod) {
        final EasyRestModel model = buildModel(path, path, method);
        model.setAuthenticationMethod(authMethod);
        return model;
    }
}
