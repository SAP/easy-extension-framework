/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.swaggerintegration;

import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.EasyRestServiceFilter;
import de.hybris.bootstrap.annotations.UnitTest;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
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
        when(easyRestServiceFilter.test(any())).thenReturn(true);
    }

    // ── Null / empty paths ────────────────────────────────────────────────────

    @Nested
    @DisplayName("Paths initialisation")
    class PathsInitialisation {

        @Test
        @DisplayName("null paths on OpenAPI → Paths object is created")
        void nullPaths_createsPathsObject() {
            when(easyRestService.getAllEasyRests()).thenReturn(List.of());
            final OpenAPI openApi = new OpenAPI(); // paths are null by default

            customizer.customise(openApi);

            assertNotNull(openApi.getPaths(), "Paths should be initialised even when null");
        }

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
}
