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
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyRestOpenApiCustomizer}.
 */
@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class EasyRestOpenApiCustomizerTest {

    private EasyRestOpenApiCustomizer customizer;

    @Mock
    private EasyRestService easyRestService;

    @Mock
    private EasyRestServiceFilter easyRestServiceFilter;

    @Before
    public void setUp() {
        customizer = new EasyRestOpenApiCustomizer(easyRestService, easyRestServiceFilter);
        when(easyRestServiceFilter.test(any())).thenReturn(true);
    }

    // ── Null paths: OpenAPI without existing paths should get new Paths ──────

    @Test
    public void customise_withNullPaths_createsPaths() {
        OpenAPI openApi = new OpenAPI(); // paths are null by default
        when(easyRestService.getAllEasyRests()).thenReturn(List.of());

        customizer.customise(openApi);

        assertNotNull("Paths should be initialised even when null", openApi.getPaths());
    }

    // ── GET method ────────────────────────────────────────────────────────────

    @Test
    public void customise_getMethod_registersGetOperation() {
        EasyRestModel model = buildModel("testGet", "/easy/products", HTTPMethods.GET);
        when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        customizer.customise(openApi);

        PathItem pathItem = openApi.getPaths().get("/easy/products");
        assertNotNull(pathItem);
        assertNotNull("GET operation should be registered", pathItem.getGet());
        assertNull("POST should not be set", pathItem.getPost());
    }

    // ── POST method ───────────────────────────────────────────────────────────

    @Test
    public void customise_postMethod_registersPostOperation() {
        EasyRestModel model = buildModel("testPost", "/easy/orders", HTTPMethods.POST);
        when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        customizer.customise(openApi);

        PathItem pathItem = openApi.getPaths().get("/easy/orders");
        assertNotNull(pathItem);
        assertNotNull("POST operation should be registered", pathItem.getPost());
    }

    // ── PUT method ────────────────────────────────────────────────────────────

    @Test
    public void customise_putMethod_registersPutOperation() {
        EasyRestModel model = buildModel("testPut", "/easy/items", HTTPMethods.PUT);
        when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        customizer.customise(openApi);

        PathItem pathItem = openApi.getPaths().get("/easy/items");
        assertNotNull(pathItem);
        assertNotNull("PUT operation should be registered", pathItem.getPut());
    }

    // ── DELETE method ─────────────────────────────────────────────────────────

    @Test
    public void customise_deleteMethod_registersDeleteOperation() {
        EasyRestModel model = buildModel("testDelete", "/easy/items/1", HTTPMethods.DELETE);
        when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        customizer.customise(openApi);

        PathItem pathItem = openApi.getPaths().get("/easy/items/1");
        assertNotNull(pathItem);
        assertNotNull("DELETE operation should be registered", pathItem.getDelete());
    }

    // ── PATCH method ──────────────────────────────────────────────────────────

    @Test
    public void customise_patchMethod_registersPatchOperation() {
        EasyRestModel model = buildModel("testPatch", "/easy/items/2", HTTPMethods.PATCH);
        when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        customizer.customise(openApi);

        PathItem pathItem = openApi.getPaths().get("/easy/items/2");
        assertNotNull(pathItem);
        assertNotNull("PATCH operation should be registered", pathItem.getPatch());
    }

    // ── Path with leading slash: no double slash ──────────────────────────────

    @Test
    public void customise_pathWithLeadingSlash_doesNotProduceDoubleSlash() {
        EasyRestModel model = buildModel("testSlash", "/easy/catalog", HTTPMethods.GET);
        when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        customizer.customise(openApi);

        // Path should be /easy/catalog, NOT //easy/catalog
        assertNotNull("Should find path /easy/catalog", openApi.getPaths().get("/easy/catalog"));
        assertNull("Should not create double-slash path", openApi.getPaths().get("//easy/catalog"));
    }

    // ── Path without leading slash: prefix is added ───────────────────────────

    @Test
    public void customise_pathWithoutLeadingSlash_prefixAdded() {
        EasyRestModel model = buildModel("testNoSlash", "easy/catalog", HTTPMethods.GET);
        when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        customizer.customise(openApi);

        assertNotNull("Should find path /easy/catalog", openApi.getPaths().get("/easy/catalog"));
    }

    // ── Filter excludes non-matching services ─────────────────────────────────

    @Test
    public void customise_filteredOutServices_notAddedToPaths() {
        EasyRestModel model = buildModel("occOnly", "/easy/occOnly", HTTPMethods.GET);
        when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));
        when(easyRestServiceFilter.test(any())).thenReturn(false); // filter out everything

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        customizer.customise(openApi);

        assertNull("Filtered service should not appear in paths", openApi.getPaths().get("/easy/occOnly"));
    }

    // ── Summary and description are set ──────────────────────────────────────

    @Test
    public void customise_summaryAndDescription_setOnOperation() {
        EasyRestModel model = buildModel("testSummary", "/easy/summary", HTTPMethods.GET);
        model.setSwaggerSummary("My Summary");
        model.setSwaggerDescription("My Description");
        when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        customizer.customise(openApi);

        PathItem pathItem = openApi.getPaths().get("/easy/summary");
        assertNotNull(pathItem);
        assertEquals("My Summary", pathItem.getGet().getSummary());
        assertEquals("My Description", pathItem.getGet().getDescription());
    }

    // ── Valid swagger parameters JSON ─────────────────────────────────────────

    @Test
    public void customise_validSwaggerParameters_addsParametersToOperation() {
        EasyRestModel model = buildModel("testParams", "/easy/params", HTTPMethods.GET);
        model.setSwaggerParameters("[{\"name\":\"q\",\"in\":\"query\",\"required\":false}]");
        when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        // Should not throw, parameters should be parsed
        customizer.customise(openApi);

        PathItem pathItem = openApi.getPaths().get("/easy/params");
        assertNotNull(pathItem);
        assertNotNull("Parameters should be added", pathItem.getGet().getParameters());
        assertFalse(pathItem.getGet().getParameters().isEmpty());
    }

    // ── Invalid swagger parameters JSON: warning logged, no crash ────────────

    @Test
    public void customise_invalidSwaggerParameters_doesNotThrow() {
        EasyRestModel model = buildModel("testBadParams", "/easy/bad-params", HTTPMethods.GET);
        model.setSwaggerParameters("{invalid-json}");
        when(easyRestService.getAllEasyRests()).thenReturn(List.of(model));

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        // Should not throw — warning is logged
        customizer.customise(openApi);

        PathItem pathItem = openApi.getPaths().get("/easy/bad-params");
        assertNotNull(pathItem);
    }

    // ── Empty services list ───────────────────────────────────────────────────

    @Test
    public void customise_noServices_pathsRemainEmpty() {
        when(easyRestService.getAllEasyRests()).thenReturn(List.of());

        OpenAPI openApi = new OpenAPI();
        openApi.setPaths(new Paths());

        customizer.customise(openApi);

        assertTrue("No paths should be added for empty service list",
                openApi.getPaths().isEmpty());
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    private EasyRestModel buildModel(String name, String path, HTTPMethods method) {
        EasyRestModel model = new EasyRestModel();
        model.setName(name);
        model.setPath(path);
        model.setMethod(method);
        model.setType(EndpointType.EASY_REST_OCC);
        return model;
    }
}

