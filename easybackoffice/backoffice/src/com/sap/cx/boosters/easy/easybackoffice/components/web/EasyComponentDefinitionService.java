/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.cockpitng.actions.ActionDefinition;
import com.hybris.cockpitng.actions.CockpitAction;
import com.hybris.cockpitng.actions.CockpitActionRenderer;
import com.hybris.cockpitng.core.AbstractCockpitComponentDefinition;
import com.hybris.cockpitng.core.CockpitComponentDefinitionFactory;
import com.hybris.cockpitng.core.CockpitComponentInfo;
import com.hybris.cockpitng.core.WidgetDefinition;
import com.hybris.cockpitng.editors.CockpitEditorRenderer;
import com.hybris.cockpitng.editors.EditorDefinition;
import com.hybris.cockpitng.modules.core.impl.CockpitModuleComponentDefinitionService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.context.event.ContextRefreshedEvent;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Adds the widgets, actions and editors of easy extensions to the definitions of the Backoffice. Their classes come from the class loader of their extension.
 */
public class EasyComponentDefinitionService extends CockpitModuleComponentDefinitionService {

    private static final String STUB_PREFIX = "STUB_";

    private static final String DEFINITION_SUFFIX = "-definition";

    /** A file that writes into the stored configuration when the widget is loaded. An uninstallation couldn't remove it. */
    private static final String CONFIGURATION_FILE = "cockpit-config.xml";

    private EasyBackofficeComponents easyBackofficeComponents;

    @Override
    public void onApplicationEvent(final ContextRefreshedEvent event) {
        super.onApplicationEvent(event);
        if (this.isInitialized()) {
            easyBackofficeComponents.connect();
        }
    }

    /**
     * Creates the definitions of an extension and checks them.
     *
     * @param bundle the version of the extension, it gets the definitions
     * @throws BackofficeComponentsException if one of them can't be used
     */
    void createDefinitions(final BackofficeComponentsBundle bundle) {
        final Map<String, AbstractCockpitComponentDefinition> definitions = new LinkedHashMap<>();
        final Map<AbstractCockpitComponentDefinition, CockpitComponentInfo> infos = new LinkedHashMap<>();
        for (final String path : bundle.getComponentPaths()) {
            final CockpitComponentInfo info = this.createInfo(bundle, path);
            final CockpitComponentDefinitionFactory factory = this.getFactory(info);
            final AbstractCockpitComponentDefinition definition = factory.create(info);
            final String code = definition.getCode();
            if (definitions.containsKey(code) || super.getComponentDefinitionForCode(code) != null || easyBackofficeComponents.getBundles().stream()
                    .filter(other -> !other.getExtensionId().equals(bundle.getExtensionId())).anyMatch(other -> other.getDefinitions().containsKey(code))) {
                throw problem(bundle, path, "the id '%s' exists already", code);
            }
            definitions.put(code, definition);
            infos.put(definition, info);
            createStub(definition).ifPresent(stub -> definitions.put(stub.getCode(), stub));
        }
        final Set<String> done = new HashSet<>();
        infos.keySet().forEach(definition -> this.inherit(bundle, definitions, definition, done));
        infos.keySet().forEach(definition -> this.checkFilesAndClasses(bundle, definition));
        bundle.setDefinitions(Collections.unmodifiableMap(definitions));
        // Last, because a widget that consists of others looks for their definitions
        infos.forEach((definition, info) -> this.getFactory(info).initialize(info, definition));
    }

    private CockpitComponentDefinitionFactory getFactory(final CockpitComponentInfo info) {
        return this.getFactoryForInfo(info).orElseThrow(() -> new BackofficeComponentsException(
                String.format("%s has an unknown root element. Known are widget-definition, action-definition and editor-definition.", info.getRootPath())));
    }

    /** The Backoffice only logs an error in this file and goes on. So it is read here first. */
    private CockpitComponentInfo createInfo(final BackofficeComponentsBundle bundle, final String path) {
        if (bundle.findFile(path + "/" + CONFIGURATION_FILE) != null) {
            throw problem(bundle, path, "%s isn't supported here. Put its content into a file *-backoffice-config.xml.", CONFIGURATION_FILE);
        }
        final Path file = bundle.findFile(path + "/" + BackofficeComponentsBundle.DEFINITION_FILE);
        try (InputStream stream = Files.newInputStream(file)) {
            final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            final Element root = factory.newDocumentBuilder().parse(stream).getDocumentElement();
            if (StringUtils.isBlank(root.getAttribute("id"))) {
                throw problem(bundle, path, "it has no id");
            }
            final Properties properties = new Properties();
            final String type = StringUtils.removeEnd(root.getTagName(), DEFINITION_SUFFIX);
            properties.setProperty("component-type", type);
            properties.setProperty(type + "-id", root.getAttribute("id"));
            return new CockpitComponentInfo(properties, path, bundle.getClassLoader());
        } catch (final IOException | SAXException | ParserConfigurationException exception) {
            throw problem(bundle, path, "it can't be read: %s", exception.getMessage());
        }
    }

    private static Optional<WidgetDefinition> createStub(final AbstractCockpitComponentDefinition definition) {
        if (definition instanceof WidgetDefinition || CollectionUtils.isEmpty(definition.getInputs()) && CollectionUtils.isEmpty(definition.getOutputs())) {
            return Optional.empty();
        }
        final WidgetDefinition stub = new WidgetDefinition();
        stub.setCode(STUB_PREFIX + definition.getCode());
        stub.setInputs(definition.getInputs());
        stub.setOutputs(definition.getOutputs());
        stub.setViewURI(NO_VIEW_ZUL);
        stub.setStubWidget(true);
        return Optional.of(stub);
    }

    private void inherit(final BackofficeComponentsBundle bundle, final Map<String, AbstractCockpitComponentDefinition> definitions,
                         final AbstractCockpitComponentDefinition definition, final Set<String> done) {
        if (!(definition instanceof WidgetDefinition widget) || StringUtils.isBlank(widget.getParentCode()) || !done.add(widget.getCode())) {
            return;
        }
        final AbstractCockpitComponentDefinition own = definitions.get(widget.getParentCode());
        if (own != null) {
            this.inherit(bundle, definitions, own, done);
        }
        if (!((own == null ? super.getComponentDefinitionForCode(widget.getParentCode()) : own) instanceof WidgetDefinition parent)) {
            throw problem(bundle, widget.getResourcePath(), "its parent '%s' is no widget of the Backoffice or of this extension", widget.getParentCode());
        }
        this.fillInheritedDefinition(widget, parent, getter -> this.checkIfEmpty(widget, getter));
        widget.setDefaultSettings(this.fillInheritedSettings(widget, parent));
        widget.setViewURI(parent.getViewURI());
    }

    private void checkFilesAndClasses(final BackofficeComponentsBundle bundle, final AbstractCockpitComponentDefinition definition) {
        if (definition instanceof WidgetDefinition widget) {
            final String view = widget.getViewURI();
            if (view != null && view.startsWith(bundle.getRootPath()) && bundle.findFile(view) == null) {
                throw problem(bundle, widget.getResourcePath(), "the view '%s' is missing", StringUtils.substringAfterLast(view, "/"));
            }
            if (StringUtils.endsWith(widget.getController(), ".groovy")) {
                throw problem(bundle, widget.getResourcePath(), "the controller '%s' must be the name of a class. Its file belongs into src/main/backoffice.",
                        StringUtils.substringAfterLast(widget.getController(), "/"));
            }
            this.checkClass(bundle, definition, widget.getController(), Object.class);
        } else if (definition instanceof ActionDefinition action) {
            this.checkClass(bundle, definition, action.getActionClassName(), CockpitAction.class);
            this.checkClass(bundle, definition, action.getCustomRendererClassName(), CockpitActionRenderer.class);
        } else if (definition instanceof EditorDefinition editor) {
            this.checkClass(bundle, definition, editor.getEditorClassName(), CockpitEditorRenderer.class);
        }
    }

    private void checkClass(final BackofficeComponentsBundle bundle, final AbstractCockpitComponentDefinition definition, final String className, final Class<?> expected) {
        if (StringUtils.isBlank(className)) {
            return;
        }
        try {
            final Class<?> type = bundle.getClassLoader().loadClass(className.trim());
            if (!expected.isAssignableFrom(type)) {
                throw problem(bundle, definition.getResourcePath(), "the class %s must be a %s", className, expected.getName());
            }
            type.getConstructor();
        } catch (final ClassNotFoundException exception) {
            throw problem(bundle, definition.getResourcePath(), "the class %s is missing", className);
        } catch (final NoSuchMethodException exception) {
            throw problem(bundle, definition.getResourcePath(), "the class %s needs a public constructor without parameters", className);
        }
    }

    private static BackofficeComponentsException problem(final BackofficeComponentsBundle bundle, final String path, final String message, final Object... values) {
        return new BackofficeComponentsException(String.format("widgets/%s/%s of extension '%s': %s", StringUtils.removeStart(path, bundle.getRootPath()),
                BackofficeComponentsBundle.DEFINITION_FILE, bundle.getExtensionId(), String.format(message, values)));
    }

    @Override
    public AbstractCockpitComponentDefinition getComponentDefinitionForCode(final String code) {
        return easyBackofficeComponents.findByDefinition(code).map(bundle -> bundle.getDefinitions().get(code)).orElseGet(() -> super.getComponentDefinitionForCode(code));
    }

    @Override
    public <T extends AbstractCockpitComponentDefinition> T getComponentDefinitionForCode(final String code, final Class<T> componentType) {
        final AbstractCockpitComponentDefinition definition = this.getComponentDefinitionForCode(code);
        return componentType.isInstance(definition) ? componentType.cast(definition) : null;
    }

    @Override
    public List<AbstractCockpitComponentDefinition> getAllComponentDefinitions() {
        final List<AbstractCockpitComponentDefinition> definitions = new ArrayList<>(super.getAllComponentDefinitions());
        easyBackofficeComponents.getBundles().forEach(bundle -> definitions.addAll(bundle.getDefinitions().values()));
        return definitions;
    }

    @Override
    public <T extends AbstractCockpitComponentDefinition> List<T> getComponentDefinitionsByClass(final Class<T> componentType) {
        return this.getAllComponentDefinitions().stream().filter(componentType::isInstance).map(componentType::cast).collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public Map<String, WidgetDefinition> getStubWidgetDefinitions() {
        final Map<String, WidgetDefinition> stubs = new LinkedHashMap<>(super.getStubWidgetDefinitions());
        easyBackofficeComponents.getBundles().forEach(bundle -> bundle.getDefinitions().forEach((code, definition) -> {
            if (definition instanceof WidgetDefinition widget && widget.isStubWidget()) {
                stubs.put(code, widget);
            }
        }));
        return Collections.unmodifiableMap(stubs);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T createAutowiredComponent(final AbstractCockpitComponentDefinition root, final String className, final ApplicationContext context, final boolean cachedInstance)
            throws ReflectiveOperationException {
        final Optional<BackofficeComponentsBundle> owner = easyBackofficeComponents.findByDefinition(root);
        if (owner.isEmpty()) {
            return super.createAutowiredComponent(root, className, context, cachedInstance);
        }
        final BackofficeComponentsBundle bundle = owner.get();
        final Class<?> type = bundle.getClassLoader().loadClass(className);
        // As for all components: with sockets, each user needs an instance of their own
        if (!cachedInstance || bundle.getDefinitions().containsKey(STUB_PREFIX + root.getCode())) {
            return (T) this.createClassInstance(context, type);
        }
        final Map<String, Object> cache = bundle.getCachedComponents();
        synchronized (cache) {
            Object component = cache.get(className);
            if (component == null) {
                component = this.createClassInstance(context, type);
                cache.put(className, component);
            }
            return (T) component;
        }
    }

    @Override
    @SuppressWarnings("removal")
    public ClassLoader getClassLoader(final AbstractCockpitComponentDefinition definition) {
        return easyBackofficeComponents.findByDefinition(definition).map(bundle -> (ClassLoader) bundle.getClassLoader()).orElseGet(() -> super.getClassLoader(definition));
    }

    public void setEasyBackofficeComponents(final EasyBackofficeComponents easyBackofficeComponents) {
        this.easyBackofficeComponents = easyBackofficeComponents;
    }

}
