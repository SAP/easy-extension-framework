/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.services.impl;

import com.hybris.backoffice.events.AbstractBackofficeEventListener;
import com.hybris.cockpitng.core.config.CockpitConfigurationException;
import com.hybris.cockpitng.core.config.CockpitConfigurationService;
import com.hybris.cockpitng.core.config.impl.DefaultCockpitConfigurationService;
import com.hybris.cockpitng.core.config.impl.jaxb.Config;
import com.hybris.cockpitng.core.config.impl.jaxb.Context;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventType;
import com.sap.cx.boosters.easy.easybackoffice.labels.EasyResourcesLabelLocator;
import com.sap.cx.boosters.easy.easybackoffice.services.BackofficeConfigUpdateService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The type Default backoffice config update service.
 */
public class DefaultBackofficeConfigUpdateService implements BackofficeConfigUpdateService, InitializingBean {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultBackofficeConfigUpdateService.class);

    public static final String LABELS = "labels";

    /** Cached JAXBContext - creating it is expensive and it is thread-safe. */
    private static JAXBContext jaxbContext;

    private final Map<Path, EasyResourcesLabelLocator> easyExtensionResourceLocators = new ConcurrentHashMap<>();

    private CockpitConfigurationService cockpitConfigurationService;

    private AbstractBackofficeEventListener<BackofficeConfigurationUpdateEvent> backofficeConfigurationUpdateEventListener;

    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    private EasyLogger easyLogger;

    @Override
    public Config parseConfiguration(String configString) {
        if (StringUtils.isEmpty(configString)) {
            throw new UnsupportedOperationException("Configuration can not be empty...");
        }

        try {
            return parseConfigFromXml(configString);
        } catch (JAXBException | XMLStreamException exception) {
            throw new IllegalArgumentException("Couldn't parse the configuration", exception);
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
        var rootConfig = getConfigService().loadRootConfiguration();

        boolean updated = updateMainConfig(rootConfig, config);
        if (updated) {
            getConfigService().storeRootConfig(rootConfig);
        }
        return updated;
    }

    private boolean updateMainConfig(final Config mainRootConfig, final Config rootConfig) {
        var updated = false;
        for (final Context context : rootConfig.getContext()) {
            updated |= updateMainConfig(mainRootConfig, context);
        }
        return updated;
    }

    private boolean updateMainConfig(final Config mainRootConfig, final Context context) {
        var updated = false;
        final Object element = context.getAny();
        if (element != null) {
            final Map<String, String> ctx = getConfigService().getContext(context);

            Context mainContext;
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
                mainContext = mainContextList.getLast();
            }

            if (mainContext != null) {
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
        return getJAXBContext().createUnmarshaller();
    }

    private Config parseConfigFromXml(String configString) throws JAXBException, XMLStreamException {
        final var xif = XMLInputFactory.newFactory();
        xif.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        xif.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        var unmarshaller = createUnmarshaller();
        return (Config) unmarshaller.unmarshal(
                xif.createXMLStreamReader(new ByteArrayInputStream(configString.getBytes(StandardCharsets.UTF_8))));
    }

    private static synchronized JAXBContext getJAXBContext() throws JAXBException {
        if (jaxbContext == null) {
            jaxbContext = JAXBContext.newInstance(Config.class);
        }
        return jaxbContext;
    }

    protected void listenEvent(BackofficeConfigurationUpdateEvent event) {
        final EasyLocalEventModel easyLocalEvent = easyLocalEventGenericDao
                .find(Map.of(EasyLocalEventModel.CODE, event.getEasyLocalEventId())).getFirst();
        final EasyExtensionTaskType taskType = event.getEventType() == BackofficeConfigurationEventType.RESET
                ? EasyExtensionTaskType.BACKOFFICECONFIGUNINSTALL : EasyExtensionTaskType.BACKOFFICECONFIGUPDATE;
        try {
            if (event.getEventType() == BackofficeConfigurationEventType.UPDATE) {
                String configurationPath = event.getConfigurationPath();
                LOG.debug("Backoffice configuration path is: {}", configurationPath);
                if (this.updateConfiguration(Files.readString(Path.of(configurationPath)))) {
                    LOG.debug("Backoffice configuration update is processed...");
                } else {
                    throw new IllegalStateException("Backoffice configuration update could not be processed...");
                }
                registerLabelLocator(event);
            } else if (event.getEventType() == BackofficeConfigurationEventType.RESET) {
                cockpitConfigurationService.resetToDefaults();
            } else if (event.getEventType() == BackofficeConfigurationEventType.LOAD_LABELS) {
                registerLabelLocator(event);
            } else {
                throw new UnsupportedOperationException("Unknown event type: " + event.getEventType());
            }

        } catch (final Exception e) {
            easyLogger.logError(easyLocalEvent, taskType, e);
        }
    }

    private void registerLabelLocator(BackofficeConfigurationUpdateEvent event) throws IOException {
        try (Stream<Path> pathStream = Files.list(Path.of(event.getConfigurationPath()).getParent())) {
            pathStream
                    .filter(Files::isDirectory)
                    .filter(path -> LABELS.equals(path.getFileName().toString()))
                    .forEach(path -> {
                        LOG.debug("Registering label locator for easy extension id '{}', labels at '{}'",
                                event.getEasyExtensionId(), path);
                        // Use computeIfAbsent to avoid creating a new locator if one already exists
                        final EasyResourcesLabelLocator labelLocator = easyExtensionResourceLocators.computeIfAbsent(
                                path, p -> new EasyResourcesLabelLocator());
                        labelLocator.setLocation(path.toString());
                        labelLocator.setName(LABELS);
                        labelLocator.init();
                        LOG.debug("Registered label locator for easy extension id '{}'", event.getEasyExtensionId());
                    });
        }
    }

    /**
     * Sets cockpit configuration service.
     *
     * @param cockpitConfigurationService the cockpit configuration service
     */
    public void setCockpitConfigurationService(CockpitConfigurationService cockpitConfigurationService) {
        this.cockpitConfigurationService = cockpitConfigurationService;
    }

    public void setBackofficeConfigurationUpdateEventListener(
            AbstractBackofficeEventListener<BackofficeConfigurationUpdateEvent> backofficeConfigurationUpdateEventListener) {
        this.backofficeConfigurationUpdateEventListener = backofficeConfigurationUpdateEventListener;
    }

    public void setEasyLocalEventGenericDao(final GenericDao<EasyLocalEventModel> easyLocalEventGenericDao) {
        this.easyLocalEventGenericDao = easyLocalEventGenericDao;
    }

    public void setEasyLogger(final EasyLogger easyLogger) {
        this.easyLogger = easyLogger;
    }

    @Override
    public void afterPropertiesSet() {
        LOG.debug("Registering callback for backoffice configuration update...");
        this.backofficeConfigurationUpdateEventListener.registerCallback(this::listenEvent);
    }

}
