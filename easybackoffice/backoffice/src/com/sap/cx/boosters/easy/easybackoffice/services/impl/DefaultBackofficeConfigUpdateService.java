/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.services.impl;

import com.hybris.backoffice.events.AbstractBackofficeEventListener;
import com.hybris.backoffice.events.ExternalEventCallback;
import com.hybris.cockpitng.core.config.CockpitConfigurationException;
import com.hybris.cockpitng.core.config.CockpitConfigurationService;
import com.hybris.cockpitng.core.config.impl.DefaultCockpitConfigurationService;
import com.hybris.cockpitng.core.config.impl.jaxb.Config;
import com.hybris.cockpitng.core.config.impl.jaxb.Context;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeConfigurationFiles;
import com.sap.cx.boosters.easy.easybackoffice.components.web.EasyCockpitConfigurationService;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventType;
import com.sap.cx.boosters.easy.easybackoffice.labels.EasyResourcesLabelLocator;
import com.sap.cx.boosters.easy.easybackoffice.services.BackofficeConfigUpdateService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import javax.xml.namespace.QName;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import org.zkoss.util.resource.Labels;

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
public class DefaultBackofficeConfigUpdateService implements BackofficeConfigUpdateService, InitializingBean, DisposableBean {

    /** One object, because each method reference is a new one and could not be removed again */
    private final ExternalEventCallback<BackofficeConfigurationUpdateEvent> callback = this::listenEvent;

    private static final Logger LOG = LoggerFactory.getLogger(DefaultBackofficeConfigUpdateService.class);

    public static final String LABELS = "labels";

    /**
     * Namespace of the attribute that says which file of which extension has added an entry. The attribute has no
     * value, because Backoffice only uses attributes with a value to find an entry.
     */
    static final String OWNER_NAMESPACE = "https://sap.github.io/easy-extension-framework/backoffice";

    /** Cached JAXBContext - creating it is expensive and it is thread-safe. */
    private static JAXBContext jaxbContext;

    private final Map<Path, EasyResourcesLabelLocator> easyExtensionResourceLocators = new ConcurrentHashMap<>();

    private CockpitConfigurationService cockpitConfigurationService;

    private AbstractBackofficeEventListener<BackofficeConfigurationUpdateEvent> backofficeConfigurationUpdateEventListener;

    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    private EasyLogger easyLogger;

    private BackofficeConfigurationFiles backofficeConfigurationFiles;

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
        return this.updateConfiguration(this.parseConfiguration(configString), null);
    }

    @Override
    public boolean updateConfiguration(final String extensionId, final String fileName, final String configString) throws CockpitConfigurationException {
        return this.updateConfiguration(this.parseConfiguration(configString), ownerOf(extensionId, fileName));
    }

    private boolean updateConfiguration(final Config config, final QName owner) throws CockpitConfigurationException {
        var rootConfig = getConfigService().loadRootConfiguration();

        final Set<Object> written = Collections.newSetFromMap(new IdentityHashMap<>());
        boolean updated = updateMainConfig(rootConfig, config, owner, written);
        if (owner != null) {
            // Entries that the file had in an earlier version
            updated |= rootConfig.getContext().removeIf(context -> isOwnedBy(context, owner) && !written.contains(context.getAny()));
        }
        if (updated) {
            getConfigService().storeRootConfig(rootConfig);
        }
        return updated;
    }

    /** Adds the configurations of all easy extensions that this node has loaded. One that can't be read doesn't stop the others. */
    protected void addInstalledConfigurations() {
        backofficeConfigurationFiles.getAll().forEach((extensionId, files) -> files.forEach(file -> {
            try {
                this.updateConfiguration(extensionId, file.getFileName().toString(), Files.readString(file));
                LOG.info("Added the Backoffice configuration '{}' of easy extension '{}' again after a reset", file.getFileName(), extensionId);
            } catch (final Exception exception) {
                LOG.error("The Backoffice configuration '{}' of easy extension '{}' is lost by the reset. Reload the extension.", file, extensionId, exception);
            }
        }));
    }

    /** If the stored configuration has no entries of a file, there was a reset while no node had loaded the extension. */
    private boolean isStored(final String extensionId, final String fileName) throws CockpitConfigurationException {
        final QName owner = ownerOf(extensionId, fileName);
        return getConfigService().loadRootConfiguration().getContext().stream().anyMatch(context -> isOwnedBy(context, owner));
    }

    private static QName ownerOf(final String extensionId, final String fileName) {
        final StringBuilder name = new StringBuilder("extension_");
        (extensionId + "/" + fileName).chars().forEach(character -> {
            // Only characters that are allowed in the name of an attribute
            if (character < 128 && (Character.isLetterOrDigit(character) || character == '-' || character == '.')) {
                name.append((char) character);
            } else {
                name.append(String.format("_x%04X_", character));
            }
        });
        return new QName(OWNER_NAMESPACE, name.toString());
    }

    private static boolean isOwnedBy(final Context context, final QName owner) {
        return context.getOtherAttributes().containsKey(owner);
    }

    private static boolean hasOwner(final Context context) {
        return context.getOtherAttributes().keySet().stream().anyMatch(name -> OWNER_NAMESPACE.equals(name.getNamespaceURI()));
    }

    /**
     * Finds the entry to replace: the own one of an earlier installation, or one that no extension has marked. The
     * entries of other extensions stay, and Backoffice merges all entries for the same context.
     */
    private static Context findReplaceable(final List<Context> candidates, final QName owner, final Set<Object> written) {
        if (owner == null) {
            return candidates.isEmpty() ? null : candidates.getLast();
        }
        final List<Context> open = candidates.stream().filter(context -> !written.contains(context.getAny())).toList();
        return open.stream().filter(context -> isOwnedBy(context, owner)).findFirst()
                .orElseGet(() -> open.stream().filter(context -> !hasOwner(context)).reduce((first, last) -> last).orElse(null));
    }

    private boolean updateMainConfig(final Config mainRootConfig, final Config rootConfig, final QName owner, final Set<Object> written) {
        var updated = false;
        for (final Context context : rootConfig.getContext()) {
            updated |= updateMainConfig(mainRootConfig, context, owner, written);
        }
        return updated;
    }

    private boolean updateMainConfig(final Config mainRootConfig, final Context context, final QName owner, final Set<Object> written) {
        var updated = false;
        final Object element = context.getAny();
        if (element != null) {
            final Map<String, String> ctx = getConfigService().getContext(context);

            Context mainContext = findReplaceable(findContext(mainRootConfig, ctx), owner, written);
            if (mainContext == null) {
                final String mergeBy = getFirstNotNull(context, Context::getMergeBy);
                final String parent = Optional.ofNullable(getFirstNotNull(context, Context::getParent))
                        .filter(((Predicate<String>) "auto"::equals).negate()).orElse(null);
                mainContext = new Context();
                mainContext.setMergeBy(mergeBy);
                mainContext.setParent(parent);
                getConfigService().setContext(mainContext, ctx);
                mainRootConfig.getContext().add(mainContext);
            }

            mainContext.setAny(element);
            if (owner != null) {
                mainContext.getOtherAttributes().put(owner, StringUtils.EMPTY);
                written.add(element);
            }
            updated = true;
        }

        for (final Context child : context.getContext()) {
            updated |= updateMainConfig(mainRootConfig, child, owner, written);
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
                final Path configurationFile = Path.of(configurationPath);
                if (this.updateConfiguration(event.getEasyExtensionId(), configurationFile.getFileName().toString(), Files.readString(configurationFile))) {
                    LOG.debug("Backoffice configuration update is processed...");
                } else {
                    // For example an extension that only has labels
                    LOG.debug("Backoffice configuration '{}' has no entries.", configurationPath);
                }
                registerLabelLocator(event);
            } else if (event.getEventType() == BackofficeConfigurationEventType.RESTORE) {
                final Path file = Path.of(event.getConfigurationPath());
                // If it is there, it stays as it is, with the changes that somebody has made in the Backoffice
                if (!this.isStored(event.getEasyExtensionId(), file.getFileName().toString())) {
                    this.updateConfiguration(event.getEasyExtensionId(), file.getFileName().toString(), Files.readString(file));
                }
                registerLabelLocator(event);
            } else if (event.getEventType() == BackofficeConfigurationEventType.RESET) {
                cockpitConfigurationService.resetToDefaults();
                removeLabelLocators(event.getEasyExtensionId());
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
        // The labels of the last version are in another directory, and the new version can have none
        removeLabelLocators(event.getEasyExtensionId());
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
                        labelLocator.setExtensionId(event.getEasyExtensionId());
                        labelLocator.setActive(true);
                        labelLocator.init();
                        LOG.debug("Registered label locator for easy extension id '{}'", event.getEasyExtensionId());
                    });
        }
    }

    /** ZK can only add locators. So a locator without labels stays, and is used again if the extension comes back to this directory. */
    private void removeLabelLocators(final String extensionId) {
        easyExtensionResourceLocators.values().stream().filter(locator -> locator.getExtensionId().equals(extensionId)).forEach(locator -> locator.setActive(false));
        Labels.reset();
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

    public void setBackofficeConfigurationFiles(final BackofficeConfigurationFiles backofficeConfigurationFiles) {
        this.backofficeConfigurationFiles = backofficeConfigurationFiles;
    }

    @Override
    public void afterPropertiesSet() {
        LOG.debug("Registering callback for backoffice configuration update...");
        this.backofficeConfigurationUpdateEventListener.registerCallback(callback);
        // If a project has replaced this service, EasyBackofficeServicesConfigurer has logged what doesn't work
        if (cockpitConfigurationService instanceof final EasyCockpitConfigurationService configurationService) {
            configurationService.setAfterReset(this::addInstalledConfigurations);
        }
    }

    /** The listener outlives the context of the Backoffice. An old context must not go on with the updates. */
    @Override
    public void destroy() {
        this.backofficeConfigurationUpdateEventListener.unregisterCallback(callback);
    }

}
