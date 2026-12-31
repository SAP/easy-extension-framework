/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.backoffice.config.impl.BackofficeWidgetPersistenceService;
import com.hybris.cockpitng.core.persistence.impl.jaxb.Widget;
import com.hybris.cockpitng.core.persistence.impl.jaxb.WidgetConnection;
import com.hybris.cockpitng.core.persistence.impl.jaxb.Widgets;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Adds the changes of easy extensions to the widget tree when the Backoffice reads it. They are never stored: the stored tree stays as it is, and an
 * uninstallation only has to forget them.
 */
public class EasyWidgetPersistenceService extends BackofficeWidgetPersistenceService {

    /** The widget that contains all others */
    private static final String ROOT_WIDGET = "mainSlot";

    /** What this thread reads. Reading the main tree can load the definitions, and that reads the inside of widgets that consist of others. */
    private final ThreadLocal<Reading> reading = ThreadLocal.withInitial(() -> Reading.OTHER);

    /** Collects the problems of a version that is checked */
    private final ThreadLocal<Check> currentCheck = new ThreadLocal<>();

    /** A user can still have an old tree with a widget that is gone. If the Application Orchestrator stores it, the widget must not come back. */
    private final Set<String> addedWidgetIds = ConcurrentHashMap.newKeySet();

    private EasyBackofficeComponents easyBackofficeComponents;

    @Override
    public com.hybris.cockpitng.core.Widget loadWidgetTree(final String widgetId) {
        return this.read(Reading.MAIN_TREE_NEXT, () -> super.loadWidgetTree(widgetId));
    }

    @Override
    public com.hybris.cockpitng.core.Widget loadWidgetTree(final String widgetId, final InputStream inputStream) {
        return this.read(reading.get() == Reading.MAIN_TREE_NEXT ? Reading.MAIN_TREE : Reading.OTHER, () -> super.loadWidgetTree(widgetId, inputStream));
    }

    private com.hybris.cockpitng.core.Widget read(final Reading next, final Supplier<com.hybris.cockpitng.core.Widget> action) {
        final Reading previous = reading.get();
        reading.set(next);
        try {
            return action.get();
        } finally {
            if (previous == Reading.OTHER) {
                reading.remove();
            } else {
                reading.set(previous);
            }
        }
    }

    @Override
    protected void applyExtensions(final Widgets widgets) {
        if (reading.get() == Reading.MAIN_TREE) {
            final Check check = currentCheck.get();
            if (check != null) {
                check.start(widgets);
            }
            for (final BackofficeComponentsBundle bundle : easyBackofficeComponents.getBundles()) {
                for (final WidgetTreeChanges changes : bundle.getWidgetTreeChanges()) {
                    final Widgets added = changes.read();
                    if (check != null) {
                        check.add(bundle, changes, added);
                    }
                    added.getWidgetExtension().forEach(extension -> WidgetTreeChanges.forEach(extension.getWidget(), widget -> addedWidgetIds.add(widget.getId())));
                    widgets.getWidgetExtension().addAll(added.getWidgetExtension());
                    widgets.getWidgetConnection().addAll(added.getWidgetConnection());
                    widgets.getWidgetConnectionRemove().addAll(added.getWidgetConnectionRemove());
                }
            }
        }
        super.applyExtensions(widgets);
    }

    @Override
    protected void storeWidgets(final Widgets widgets, final OutputStream outputStream) {
        this.removeAdded(widgets.getWidget());
        final List<WidgetConnection> added = new ArrayList<>();
        easyBackofficeComponents.getBundles().forEach(bundle -> bundle.getWidgetTreeChanges().forEach(changes -> added.addAll(changes.read().getWidgetConnection())));
        widgets.getWidgetConnection().removeIf(connection -> addedWidgetIds.contains(connection.getSourceWidgetId())
                || addedWidgetIds.contains(connection.getTargetWidgetId()) || added.stream().anyMatch(other -> isSame(connection, other)));
        super.storeWidgets(widgets, outputStream);
    }

    private void removeAdded(final List<Widget> widgets) {
        widgets.removeIf(widget -> addedWidgetIds.contains(widget.getId()));
        widgets.forEach(widget -> this.removeAdded(widget.getWidget()));
    }

    private static boolean isSame(final WidgetConnection first, final WidgetConnection second) {
        return first.getSourceWidgetId().equals(second.getSourceWidgetId()) && first.getOutputId().equals(second.getOutputId())
                && first.getTargetWidgetId().equals(second.getTargetWidgetId()) && first.getInputId().equals(second.getInputId());
    }

    /**
     * Checks the changes of a version that isn't installed yet.
     *
     * @param bundle    the version. The components already return it to this thread.
     * @param withTree whether the changes must fit to the current tree
     * @throws BackofficeComponentsException if there are problems
     */
    void check(final BackofficeComponentsBundle bundle, final boolean withTree) {
        final List<String> problems = new ArrayList<>();
        bundle.forEachWidget(widget -> {
            if (this.getWidgetDefinitionService().getComponentDefinitionForCode(widget.getWidgetDefinitionId()) == null) {
                problems.add(String.format("the widget '%s' has the unknown definition '%s'", widget.getId(), widget.getWidgetDefinitionId()));
            }
        });
        if (withTree && !bundle.getWidgetTreeChanges().isEmpty()) {
            final Check check = new Check(bundle);
            currentCheck.set(check);
            try {
                this.loadWidgetTree(ROOT_WIDGET);
            } finally {
                currentCheck.remove();
            }
            problems.addAll(check.problems);
        }
        if (!problems.isEmpty()) {
            throw new BackofficeComponentsException(String.format("The widget tree of extension '%s' has errors: %s", bundle.getExtensionId(), String.join("; ", problems)));
        }
    }

    public void setEasyBackofficeComponents(final EasyBackofficeComponents easyBackofficeComponents) {
        this.easyBackofficeComponents = easyBackofficeComponents;
    }

    private enum Reading {
        OTHER, MAIN_TREE_NEXT, MAIN_TREE
    }

    /** Compares the changes of one version with the tree they are added to */
    private static final class Check {

        private final BackofficeComponentsBundle checked;

        private final Set<String> widgetIds = new HashSet<>();

        private final List<String> problems = new ArrayList<>();

        private Check(final BackofficeComponentsBundle checked) {
            this.checked = checked;
        }

        private void start(final Widgets widgets) {
            WidgetTreeChanges.forEach(widgets.getWidget(), widget -> widgetIds.add(widget.getId()));
            widgets.getWidgetExtension().forEach(extension -> WidgetTreeChanges.forEach(extension.getWidget(), widget -> widgetIds.add(widget.getId())));
        }

        private void add(final BackofficeComponentsBundle bundle, final WidgetTreeChanges changes, final Widgets added) {
            added.getWidgetExtension().forEach(extension -> {
                if (bundle == checked && !widgetIds.contains(extension.getWidgetId())) {
                    problems.add(String.format("%s extends the unknown widget '%s'", changes.getFileName(), extension.getWidgetId()));
                }
                WidgetTreeChanges.forEach(extension.getWidget(), widget -> {
                    if (!widgetIds.add(widget.getId()) && bundle == checked) {
                        problems.add(String.format("%s adds a widget with the id '%s', which exists already", changes.getFileName(), widget.getId()));
                    }
                });
            });
        }

    }

}
