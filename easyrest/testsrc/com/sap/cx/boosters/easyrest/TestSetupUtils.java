/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest;

import com.sap.cx.boosters.easyrest.constants.EasyRestConstants;
import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import de.hybris.platform.catalog.jalo.CatalogManager;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.initialization.SystemSetup;
import de.hybris.platform.core.initialization.SystemSetupContext;
import de.hybris.platform.impex.systemsetup.ImpExSystemSetup;
import de.hybris.platform.jalo.CoreBasicDataCreator;
import de.hybris.platform.oauth2.constants.OAuth2Constants;
import de.hybris.platform.servicelayer.datasetup.ServiceLayerDataSetup;
import de.hybris.platform.servicelayer.internal.service.ServicelayerUtils;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.search.SearchResult;
import de.hybris.platform.util.Config;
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
 * Utility class to setup the junit tenant and run an embedded server with HTTP endpoints.
 */
public class TestSetupUtils {
    private static final String[] EXTENSIONS_TO_START = new String[]{EasyRestConstants.EXTENSIONNAME,
            OAuth2Constants.EXTENSIONNAME};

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
        params.put("init", new String[]{"Go" });

        return new SystemSetupContext(params, SystemSetup.Type.ALL, SystemSetup.Process.ALL, EasyRestConstants.EXTENSIONNAME);
    }

    private static ImpExSystemSetup getImpExSystemSetup() {
        return Registry.getApplicationContext().getBean(ImpExSystemSetup.class);
    }

    private static void setupCommerce() {
        setupCommerce((systemsetup, context) -> {
            systemsetup.createAutoImpexEssentialData(context);
            systemsetup.createAutoImpexProjectData(context);
        });
    }

    private static void setupCommerce(final BiConsumer<ImpExSystemSetup, SystemSetupContext> triggerEqualsValidator) {
        final ImpExSystemSetup setup = getImpExSystemSetup();
        final SystemSetupContext context = createSystemSetupContext();
        triggerEqualsValidator.accept(setup, context);
    }

    private static void setupCore() throws Exception {
        new CoreBasicDataCreator().createEssentialData(Collections.EMPTY_MAP, null);
        Registry.getApplicationContext().getBean(ServiceLayerDataSetup.class).setup();
        new CatalogManager().createEssentialData(Collections.singletonMap("initmethod", "init"), null);

    }

    private static boolean isEmbeddedServerDisabled() {
        if (!Config.getBoolean("easyrest.tests.embedded.server.enabled", false)) {
            LOG.info("Ignoring embedded server");
            return true;
        }
        return false;
    }

    public static void loadData() throws Exception {
        if (shouldLoadData()) {
            setupCore();
            setupCommerce();
        } else {
            LOG.info("Data are already loaded");
        }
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
