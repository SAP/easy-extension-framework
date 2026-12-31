/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.cockpitng.core.persistence.impl.jaxb.Widgets;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link WidgetTreeChanges}.
 */
@UnitTest
@DisplayName("WidgetTreeChanges Unit Tests")
class WidgetTreeChangesTest {

    @TempDir
    Path directory;

    private WidgetTreeChanges changes(final String content) throws IOException {
        return new WidgetTreeChanges(Files.writeString(directory.resolve("my-backoffice-widgets.xml"), content));
    }

    @Test
    @DisplayName("reads extensions and connections, as new objects each time")
    void readsChanges() throws IOException {
        final WidgetTreeChanges changes = changes("""
                <widgets xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:noNamespaceSchemaLocation="http://www.hybris.com/schema/cockpitng/widgets.xsd">
                    <widget-extension widgetId="backofficeMainSlot">
                        <widget id="outer" widgetDefinitionId="a" slotId="perspectives">
                            <widget id="inner" widgetDefinitionId="b" slotId="centerSlot"/>
                        </widget>
                    </widget-extension>
                    <widget-connection sourceWidgetId="inner" outputId="out" targetWidgetId="outer" inputId="in"/>
                </widgets>""");

        final Widgets widgets = changes.read();

        final List<String> ids = new ArrayList<>();
        WidgetTreeChanges.forEach(widgets.getWidgetExtension().getFirst().getWidget(), widget -> ids.add(widget.getId()));
        assertEquals(List.of("outer", "inner"), ids);
        assertEquals(1, widgets.getWidgetConnection().size());
        assertNotSame(widgets, changes.read(), "The Backoffice changes the objects");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            <widgets><widget id="a" widgetDefinitionId="b"/></widgets>                                                               | only widget-extension
            <widgets><widget-extension><widget id="a" widgetDefinitionId="b"/></widget-extension></widgets>                          | no widgetId
            <widgets><widget-extension widgetId="a"><widget id="b"/></widget-extension></widgets>                                    | no id or no widgetDefinitionId
            <widgets><widget-connection sourceWidgetId="a" outputId="b" targetWidgetId="c"/></widgets>                               | needs sourceWidgetId
            <widgets><widget-extention widgetId="a"/></widgets>                                                                      | line 1
            <widgets><widget-extension widgetId="a"></widgets>                                                                       | can't be read
            <config/>                                                                                                                | can't be read
            """)
    @DisplayName("names the file and the problem")
    void problems(final String content, final String problem) {
        final String message = assertThrows(BackofficeComponentsException.class, () -> this.changes(content)).getMessage();
        assertTrue(message.startsWith("my-backoffice-widgets.xml") && message.contains(problem), message);
    }

    @Test
    @DisplayName("does not read other files that the XML names")
    void externalEntities() throws IOException {
        final Path other = Files.writeString(directory.resolve("other.txt"), "other content");
        final String content = "<!DOCTYPE widgets [<!ENTITY other SYSTEM \"" + other.toUri() + "\">]><widgets><widget-extension widgetId=\"a\">&other;</widget-extension></widgets>";
        final String message = assertThrows(BackofficeComponentsException.class, () -> this.changes(content)).getMessage();
        assertFalse(message.contains("other content"), message);
    }

}
