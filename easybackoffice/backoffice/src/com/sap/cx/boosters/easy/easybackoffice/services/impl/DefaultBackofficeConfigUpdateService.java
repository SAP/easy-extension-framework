/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.services.impl;

import com.hybris.cockpitng.core.config.CockpitConfigurationException;
import com.hybris.cockpitng.core.config.CockpitConfigurationService;
import com.hybris.cockpitng.core.config.impl.DefaultCockpitConfigurationService;
import com.hybris.cockpitng.core.config.impl.jaxb.Config;
import com.hybris.cockpitng.core.config.impl.jaxb.Context;
import com.sap.cx.boosters.easy.easybackoffice.services.BackofficeConfigUpdateService;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Unmarshaller;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The type Default backoffice config update service.
 */
public class DefaultBackofficeConfigUpdateService implements BackofficeConfigUpdateService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultBackofficeConfigUpdateService.class);

    private CockpitConfigurationService cockpitConfigurationService;

    @Override
    public Config parseConfiguration(String configString) {
        if (StringUtils.isEmpty(configString)) {
            throw new UnsupportedOperationException("Configuration can nt be empty...");
        }

        try {
            return parseConfigFromXml(configString);
        } catch (JAXBException | XMLStreamException exception) {
            LOG.error("Couldn't parse the configuration.", exception);
            return null;
        }
    }

    private DefaultCockpitConfigurationService getConfigService() {
        return (DefaultCockpitConfigurationService) cockpitConfigurationService;
    }

    @Override
    public boolean updateConfiguration(String configString) throws CockpitConfigurationException {
        return this.updateConfiguration(this.parseConfiguration(configString));
    }

    private boolean updateConfiguration(Config config) throws CockpitConfigurationException {
        Config rootConfig = getConfigService().loadRootConfiguration();

        boolean updated = updateMainConfig(rootConfig, config);
        if (updated) {
            getConfigService().storeRootConfig(rootConfig);
        }
        return updated;
    }

    private boolean updateMainConfig(final Config mainRootConfig, final Config rootConfig) {
        boolean updated = false;
        for (final Context context : rootConfig.getContext()) {
            updated |= updateMainConfig(mainRootConfig, context);
        }
        return updated;
    }

    private boolean updateMainConfig(final Config mainRootConfig, final Context context) {
        boolean updated = false;
        final Object element = context.getAny();
        if (element != null) {
            final Map<String, String> ctx = getConfigService().getContext(context);

            Context mainContext = null;
            final List<Context> mainContextList = findContext(mainRootConfig, ctx);
            if (mainContextList.isEmpty()) {
                final String mergeBy = getFirstNotNull(context, Context::getMergeBy);
                final String parent = Optional.ofNullable(getFirstNotNull(context, Context::getParent))
                        .filter(((Predicate<String>) "auto"::equals).negate()).orElse(null);
                mainContext = new Context();
                mainContext.setMergeBy(mergeBy);
                mainContext.setParent(parent);
                getConfigService().setContext(mainContext, ctx);
                mainRootConfig.getContext().add(mainContext);
            } else {
                final Context lastOne = mainContextList.get(mainContextList.size() - 1);
                if (lastOne.getAny() == null) {
                    mainContext = lastOne;
                }
            }

            if (mainContext != null && ObjectUtils.notEqual(mainContext.getAny(), element)) {
                mainContext.setAny(element);
                updated = true;
            }
        }

        for (final Context child : context.getContext()) {
            updated |= updateMainConfig(mainRootConfig, child);
        }

        return updated;
    }

    private List<Context> findContext(final Config mainRootConfig, final Map<String, String> ctx) {
        final List<Context> mainContextList = getConfigService().findContext(mainRootConfig, ctx, false, true);
        if (CollectionUtils.isNotEmpty(mainContextList)) {
            final List<Context> result = new ArrayList<>(mainContextList);
            for (final Context context : mainContextList) {
                final Map<String, String> ctx2 = getConfigService().getContext(context);
                if (!ctx.equals(ctx2)) {
                    result.remove(context);
                }
            }
            return result;
        }
        return Collections.emptyList();
    }

    private String getFirstNotNull(final Context context, final Function<Context, String> valueSupplier) {
        if (context == null) {
            return null;
        } else {
            return Optional.of(context).map(valueSupplier)
                    .orElseGet(() -> getFirstNotNull(context.getParentContext(), valueSupplier));
        }
    }

    private Unmarshaller createUnmarshaller() throws JAXBException {
        final JAXBContext context = getJAXBContext();
        return context.createUnmarshaller();
    }

    private Config parseConfigFromXml(String configString) throws JAXBException, XMLStreamException {
        final XMLInputFactory xif = XMLInputFactory.newFactory();
        xif.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        xif.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        Unmarshaller unmarshaller = createUnmarshaller();
        return (Config) unmarshaller.unmarshal(xif.createXMLStreamReader(new ByteArrayInputStream(configString.getBytes(StandardCharsets.UTF_8))));
    }

    private JAXBContext getJAXBContext() throws JAXBException {
        return JAXBContext.newInstance(Config.class);
    }

    /**
     * Sets cockpit configuration service.
     *
     * @param cockpitConfigurationService the cockpit configuration service
     */
    public void setCockpitConfigurationService(CockpitConfigurationService cockpitConfigurationService) {
        this.cockpitConfigurationService = cockpitConfigurationService;
    }
}
