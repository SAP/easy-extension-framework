/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.labels;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link EasyResourcesLabelLocator}.
 */
@UnitTest
public class EasyResourcesLabelLocatorTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private EasyResourcesLabelLocator labelLocator;

    @Before
    public void setUp() {
        labelLocator = new EasyResourcesLabelLocator();
    }

    @Test
    public void testGetAndSetLocation() {
        labelLocator.setLocation("/some/path");
        assertEquals("/some/path", labelLocator.getLocation());
    }

    @Test
    public void testGetAndSetName() {
        labelLocator.setName("labels");
        assertEquals("labels", labelLocator.getName());
    }

    @Test
    public void testLocateReturnsStreamForExistingDefaultLabels() throws IOException {
        // given - create a labels.properties file
        final File labelsFile = temporaryFolder.newFile("labels.properties");
        Files.writeString(labelsFile.toPath(), "key=value", StandardCharsets.UTF_8);

        labelLocator.setLocation(temporaryFolder.getRoot().getAbsolutePath());
        labelLocator.setName("labels");

        // when
        final InputStream stream = labelLocator.locate(null);

        // then
        assertNotNull("Stream should not be null for existing labels file", stream);
        stream.close();
    }

    @Test
    public void testLocateReturnsStreamForLocaleSpecificLabels() throws IOException {
        // given - create a locale-specific labels file
        final File labelsFile = temporaryFolder.newFile("labels_en_US.properties");
        Files.writeString(labelsFile.toPath(), "key=value", StandardCharsets.UTF_8);

        labelLocator.setLocation(temporaryFolder.getRoot().getAbsolutePath());
        labelLocator.setName("labels");

        // when
        final InputStream stream = labelLocator.locate(Locale.US);

        // then
        assertNotNull("Stream should not be null for existing locale-specific labels file", stream);
        stream.close();
    }

    @Test
    public void testLocateReturnsNullForNonExistingFile() {
        // given
        labelLocator.setLocation(temporaryFolder.getRoot().getAbsolutePath());
        labelLocator.setName("nonexistent");

        // when
        final InputStream stream = labelLocator.locate(null);

        // then
        assertNull("Stream should be null for non-existing labels file", stream);
    }

    @Test
    public void testLocateWithTrailingSlashInLocation() throws IOException {
        // given - location already ends with /
        final File labelsFile = temporaryFolder.newFile("labels.properties");
        Files.writeString(labelsFile.toPath(), "key=value", StandardCharsets.UTF_8);

        labelLocator.setLocation(temporaryFolder.getRoot().getAbsolutePath() + "/");
        labelLocator.setName("labels");

        // when
        final InputStream stream = labelLocator.locate(null);

        // then
        assertNotNull("Stream should not be null even when location has trailing slash", stream);
        stream.close();
    }

    @Test
    public void testGetCharsetReturnsUtf8() {
        assertEquals("UTF-8", labelLocator.getCharset());
    }

    @Test
    public void testEqualsAndHashCode() {
        final EasyResourcesLabelLocator other = new EasyResourcesLabelLocator();
        labelLocator.setLocation("/path");
        labelLocator.setName("labels");
        other.setLocation("/path");
        other.setName("labels");

        assertEquals("Locators with same location and name should be equal", labelLocator, other);
        assertEquals("Hash codes should be equal for equal locators", labelLocator.hashCode(), other.hashCode());
    }

    @Test
    public void testNotEqualsWhenLocationDiffers() {
        final EasyResourcesLabelLocator other = new EasyResourcesLabelLocator();
        labelLocator.setLocation("/path1");
        labelLocator.setName("labels");
        other.setLocation("/path2");
        other.setName("labels");

        assertNotEquals("Locators with different locations should not be equal", labelLocator, other);
    }

    @Test
    public void testNotEqualsWhenNameDiffers() {
        final EasyResourcesLabelLocator other = new EasyResourcesLabelLocator();
        labelLocator.setLocation("/path");
        labelLocator.setName("labels");
        other.setLocation("/path");
        other.setName("other");

        assertNotEquals("Locators with different names should not be equal", labelLocator, other);
    }

    @Test
    public void testSelfEquality() {
        labelLocator.setLocation("/path");
        labelLocator.setName("labels");
        assertEquals("A locator should equal itself", labelLocator, labelLocator);
    }

    @Test
    public void testNotEqualsNull() {
        labelLocator.setLocation("/path");
        labelLocator.setName("labels");
        assertNotNull(labelLocator);
        assertFalse("A locator should not equal null", labelLocator.equals(null));
    }
}

