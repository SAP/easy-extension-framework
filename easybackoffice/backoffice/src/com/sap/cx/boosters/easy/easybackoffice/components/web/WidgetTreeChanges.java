/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.cockpitng.core.persistence.impl.jaxb.Widget;
import com.hybris.cockpitng.core.persistence.impl.jaxb.WidgetConnection;
import com.hybris.cockpitng.core.persistence.impl.jaxb.WidgetExtension;
import com.hybris.cockpitng.core.persistence.impl.jaxb.Widgets;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import org.apache.commons.lang3.StringUtils;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * What a file <code>*-backoffice-widgets.xml</code> of an easy extension changes in the widget tree of the Backoffice.
 */
public class WidgetTreeChanges {

    private static final JAXBContext JAXB_CONTEXT = createContext();

    private final String fileName;

    private final byte[] content;

    /**
     * @param file the file
     * @throws BackofficeComponentsException if it can't be read, or has something that an easy extension can't use
     */
    public WidgetTreeChanges(final Path file) {
        this.fileName = file.getFileName().toString();
        try {
            this.content = Files.readAllBytes(file);
        } catch (final IOException exception) {
            throw new BackofficeComponentsException(String.format("%s can't be read: %s", fileName, exception.getMessage()), exception);
        }
        this.check(this.read());
    }

    public String getFileName() {
        return fileName;
    }

    /**
     * @return the changes. They are new objects each time, because the Backoffice makes them a part of its tree and changes them.
     */
    public Widgets read() {
        final List<String> problems = new ArrayList<>();
        try {
            final XMLInputFactory factory = XMLInputFactory.newFactory();
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
            final Unmarshaller unmarshaller = JAXB_CONTEXT.createUnmarshaller();
            unmarshaller.setEventHandler(event -> {
                problems.add(String.format("line %d: %s", event.getLocator().getLineNumber(), event.getMessage()));
                return true;
            });
            final Object root = unmarshaller.unmarshal(factory.createXMLStreamReader(new ByteArrayInputStream(content)));
            if (problems.isEmpty() && root instanceof Widgets widgets) {
                return widgets;
            }
        } catch (final JAXBException | XMLStreamException exception) {
            final Throwable cause = exception instanceof JAXBException jaxb && jaxb.getLinkedException() != null ? jaxb.getLinkedException() : exception;
            throw new BackofficeComponentsException(String.format("%s can't be read: %s", fileName, cause.getMessage()), exception);
        }
        throw new BackofficeComponentsException(String.format("%s can't be read: %s", fileName, String.join("; ", problems)));
    }

    private void check(final Widgets widgets) {
        if (!widgets.getWidget().isEmpty() || !widgets.getImports().isEmpty() || !widgets.getRequires().isEmpty()) {
            throw new BackofficeComponentsException(String.format(
                    "%s: only widget-extension, widget-connection and widget-connection-remove are possible. Put a new widget into a widget-extension of the widget that contains it.", fileName));
        }
        for (final WidgetExtension extension : widgets.getWidgetExtension()) {
            if (StringUtils.isBlank(extension.getWidgetId())) {
                throw new BackofficeComponentsException(String.format("%s: a widget-extension has no widgetId", fileName));
            }
            forEach(extension.getWidget(), widget -> {
                if (StringUtils.isAnyBlank(widget.getId(), widget.getWidgetDefinitionId())) {
                    throw new BackofficeComponentsException(String.format("%s: a widget in the extension of '%s' has no id or no widgetDefinitionId", fileName, extension.getWidgetId()));
                }
            });
        }
        for (final WidgetConnection connection : widgets.getWidgetConnection()) {
            if (StringUtils.isAnyBlank(connection.getSourceWidgetId(), connection.getOutputId(), connection.getTargetWidgetId(), connection.getInputId())) {
                throw new BackofficeComponentsException(String.format("%s: a widget-connection needs sourceWidgetId, outputId, targetWidgetId and inputId", fileName));
            }
        }
    }

    /** Visits the widgets and all widgets that they contain */
    static void forEach(final List<Widget> widgets, final Consumer<Widget> visitor) {
        for (final Widget widget : widgets) {
            visitor.accept(widget);
            forEach(widget.getWidget(), visitor);
        }
    }

    private static JAXBContext createContext() {
        try {
            return JAXBContext.newInstance(Widgets.class);
        } catch (final JAXBException exception) {
            throw new IllegalStateException(exception);
        }
    }

}
