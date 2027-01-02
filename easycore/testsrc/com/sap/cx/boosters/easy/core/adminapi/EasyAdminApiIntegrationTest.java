/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi;

import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The controllers with the real services and the database. Only the web application adminapi has them as beans.
 */
@IntegrationTest
@Transactional
class EasyAdminApiIntegrationTest extends ServicelayerJUnit5BaseTest {

    private static final String IMPEX_SETUP = "/easycore/test/extension/service/easyextensionservice-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/extension/service/easyextensionservice-integration-test-cleanup.impex";
    private static final String REPOSITORY = "/easy/repositories/it-ext-svc-repo";

    @Resource
    private ImportService importService;

    @Resource
    private ConfigurationService configurationService;

    private AnnotationConfigWebApplicationContext context;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        importService.importData(new ClasspathImpExResource(IMPEX_SETUP, "utf-8"));
        // As in the web application adminapi, which has the context of SAP Commerce as its parent
        context = new AnnotationConfigWebApplicationContext();
        context.setParent(Registry.getCoreApplicationContext());
        context.setServletContext(new MockServletContext());
        context.register(WebConfiguration.class, EasyRepositoryAdminApiController.class, EasyExtensionAdminApiController.class, EasyEventAdminApiController.class, EasyEventLogSecrets.class);
        context.refresh();
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        configurationService.getConfiguration().setProperty(AbstractEasyAdminApiController.ENABLED, "true");
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("client", null, "ROLE_ADMINGROUP", "SCOPE_easy_admin"));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        context.close();
        configurationService.getConfiguration().setProperty(AbstractEasyAdminApiController.ENABLED, "false");
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
    }

    @Test
    void api_isSwitchedOffByDefault() throws Exception {
        configurationService.getConfiguration().clearProperty(AbstractEasyAdminApiController.ENABLED);

        mockMvc.perform(get(REPOSITORY)).andExpect(status().isForbidden());
    }

    @Test
    void repositoryAndExtensions_areRead() throws Exception {
        mockMvc.perform(get("/easy/repositories")).andExpect(status().isOk()).andExpect(jsonPath("$.repositories[*].code", hasItem("it-ext-svc-repo")));
        mockMvc.perform(get(REPOSITORY)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value("it-ext-svc-repo"));
        mockMvc.perform(get(REPOSITORY + "/extensions")).andExpect(status().isOk()).andExpect(jsonPath("$.extensions[*].id", hasItem("it-demo")));
        mockMvc.perform(get(REPOSITORY + "/extensions/it-demo")).andExpect(status().isOk()).andExpect(jsonPath("$.repository").value("it-ext-svc-repo"));
        mockMvc.perform(get(REPOSITORY + "/extensions/it-demo/nodes")).andExpect(status().isOk()).andExpect(jsonPath("$.nodes").isArray());
    }

    @Test
    void whatDoesNotExist_isNotFound() throws Exception {
        for (final String path : List.of("/easy/repositories/none", REPOSITORY + "/extensions/none", "/easy/events/none", "/easy/repositories/none/plan?action=install")) {
            mockMvc.perform(get(path)).andExpect(status().isNotFound()).andExpect(jsonPath("$.errors[0].type").value("NotFoundError"));
        }
    }

    @Test
    void actionsForAllExtensions_needTheSwitchOfTheRepository() throws Exception {
        for (final String action : List.of("install", "reload", "uninstall")) {
            mockMvc.perform(get(REPOSITORY + "/plan?action=" + action)).andExpect(status().isOk()).andExpect(jsonPath("$.problems").isNotEmpty());
            mockMvc.perform(post(REPOSITORY + "/" + action)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.errors[0].type").value("ValidationError"));
        }
    }

    @Test
    void release_isOnlyForSystemRepositories() throws Exception {
        mockMvc.perform(post(REPOSITORY + "/update").contentType(MediaType.APPLICATION_JSON).content("{\"release\": \"v1\"}"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.errors[0].type").value("ValidationError"));
    }

    @Configuration
    @EnableWebMvc
    static class WebConfiguration {
        // Only for its annotations
    }
}
