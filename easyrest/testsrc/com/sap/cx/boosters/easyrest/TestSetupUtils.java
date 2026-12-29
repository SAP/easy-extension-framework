/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest;

import com.google.common.collect.Sets;
import com.sap.cx.boosters.easyrest.constants.EasyrestConstants;
import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.service.impl.EasyRestServiceTest;
import com.sap.cx.commerce.platform.oauth2.authorizationserver.constants.AuthorizationserverConstants;
import de.hybris.platform.catalog.jalo.CatalogManager;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.initialization.SystemSetup;
import de.hybris.platform.core.initialization.SystemSetupContext;
import de.hybris.platform.core.model.security.PrincipalGroupModel;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.core.systemsetup.CoreSystemSetup;
import de.hybris.platform.impex.systemsetup.ImpExSystemSetup;
import de.hybris.platform.servicelayer.datasetup.ServiceLayerDataSetup;
import de.hybris.platform.servicelayer.exceptions.ModelNotFoundException;
import de.hybris.platform.servicelayer.internal.service.ServicelayerUtils;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.search.SearchResult;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.util.Config;
import de.hybris.platform.webservicescommons.model.OAuthClientDetailsModel;
import de.hybris.platform.webservicescommons.testsupport.server.EmbeddedServerController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

import static java.lang.String.format;
import static java.util.Map.of;


/**
 * Utility class to set up the junit tenant and run an embedded server with HTTP endpoints.
 */
public class TestSetupUtils {
    private static final String[] EXTENSIONS_TO_START = new String[]{EasyrestConstants.EXTENSIONNAME,
            AuthorizationserverConstants.EXTENSIONNAME};

    private static final Logger LOG = LoggerFactory.getLogger(TestSetupUtils.class);

    private static boolean shouldLoadData() {
        if (ServicelayerUtils.isSystemInitialized()) {
            final FlexibleSearchService flexibleSearchService = Registry.getApplicationContext()
                    .getBean(FlexibleSearchService.class);
            final String query = format("SELECT {%s} FROM {%s} WHERE {%s} = ?name", EasyRestGroupModel.PK,
                    EasyRestGroupModel._TYPECODE, EasyRestGroupModel.NAME);
            final SearchResult<Object> result = flexibleSearchService.search(query, of(EasyRestGroupModel.NAME, "Test"));
            return result.getCount() == 0;
        } else {
            return true;
        }
    }

    private static SystemSetupContext createSystemSetupContext() {
        final Map<String, String[]> params = new HashMap<>();
        params.put("init", new String[]{"Go"});

        return new SystemSetupContext(params, SystemSetup.Type.ALL, SystemSetup.Process.ALL, EasyrestConstants.EXTENSIONNAME);
    }

    private static ImpExSystemSetup getImpExSystemSetup() {
        return Registry.getApplicationContext().getBean(ImpExSystemSetup.class);
    }

    private static void setupCommerce() {
        setupCommerce((systemSetup, context) -> {
            systemSetup.createAutoImpexEssentialData(context);
            systemSetup.createAutoImpexProjectData(context);
        });
    }

    private static void setupCommerce(final BiConsumer<ImpExSystemSetup, SystemSetupContext> triggerEqualsValidator) {
        final ImpExSystemSetup setup = getImpExSystemSetup();
        final SystemSetupContext context = createSystemSetupContext();
        triggerEqualsValidator.accept(setup, context);
    }

    private static void loginAdmin() {
        final UserService userService = Registry.getApplicationContext().getBean("userService", UserService.class);
        userService.setCurrentUser(userService.getAdminUser());
    }

    private static void setupCore() throws Exception {
        Registry.getApplicationContext().getBean("coreSystemSetup", CoreSystemSetup.class).createEssentialData(null);
        Registry.getApplicationContext().getBean(ServiceLayerDataSetup.class).setup();
        new CatalogManager().createEssentialData(Collections.singletonMap("initmethod", "init"), null);
    }

    private static void createTestUserAndOAuthClient() {
        UserService userService = Registry.getApplicationContext().getBean("userService", UserService.class);
        ModelService modelService = Registry.getApplicationContext().getBean("modelService", ModelService.class);
        if (!userService.isUserExisting(EasyRestServiceTest.USERNAME)) {
            final PrincipalGroupModel adminGroup = userService.getAdminUserGroup();

            EmployeeModel employee = modelService.create(EmployeeModel.class);
            employee.setUid(EasyRestServiceTest.USERNAME);
            employee.setName(EasyRestServiceTest.USERNAME);
            employee.setGroups(Sets.newHashSet(adminGroup));
            employee.setPassword(EasyRestServiceTest.PASSWORD);
            employee.setLoginDisabled(false);
            employee.setPasswordEncoding(userService.getAdminUser().getPasswordEncoding());
            modelService.save(employee);
        }
        OAuthClientDetailsModel oAuthClientDetails = modelService.create(OAuthClientDetailsModel.class);
        oAuthClientDetails.setClientId(EasyRestServiceTest.CLIENT_ID);

        try {
            FlexibleSearchService flexibleSearchService = Registry.getApplicationContext().getBean("flexibleSearchService", FlexibleSearchService.class);
            flexibleSearchService.getModelByExample(oAuthClientDetails);
        } catch (ModelNotFoundException ex) {
            LOG.debug(ex.getMessage(), ex);
            oAuthClientDetails.setClientSecret(EasyRestServiceTest.CLIENT_SECRET);
            oAuthClientDetails.setScope(Collections.singleton("basic"));
            oAuthClientDetails.setAuthorizedGrantTypes(Collections.singleton("client_credentials"));
            oAuthClientDetails.setAuthorities(Collections.singleton("ROLE_EASY_REST"));
            modelService.save(oAuthClientDetails);
        }
    }


    private static boolean isEmbeddedServerDisabled() {
        if (!Config.getBoolean("easyrest.tests.embedded.server.enabled", false)) {
            LOG.info("Ignoring embedded server");
            return true;
        }
        return false;
    }

    public static void loadData() throws Exception {
        loginAdmin();
        if (shouldLoadData()) {
            setupCore();
            setupCommerce();
        } else {
            LOG.info("Data are already loaded");
        }
        createTestUserAndOAuthClient();
        EasyRestTestServices.register();
    }

    public static void startServer() {
        startServer(EXTENSIONS_TO_START);
    }

    public static void startServer(final String[] ext) {
        try {
            if (isEmbeddedServerDisabled())
                return;

            LOG.info("Starting embedded server");
            final EmbeddedServerController controller = Registry.getApplicationContext().getBean(EmbeddedServerController.class);
            controller.start(ext);
            LOG.info("embedded server is running");
        } catch (Throwable t) {
            LOG.error("Unexpected error when starting server", t);
            throw t;
        }
    }

    public static void stopServer() {
        try {
            if (isEmbeddedServerDisabled())
                return;

            LOG.info("Stopping embedded server");
            final EmbeddedServerController controller = Registry.getApplicationContext().getBean(EmbeddedServerController.class);
            controller.stop();
            LOG.info("Stopped embedded server");
        } catch (Throwable t) {
            LOG.error("Unexpected error when stopping server", t);
            throw t;
        }
    }
}
