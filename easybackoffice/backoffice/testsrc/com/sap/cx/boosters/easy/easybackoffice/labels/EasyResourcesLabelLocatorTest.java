/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.labels;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link EasyResourcesLabelLocator}.
 */
@UnitTest
@DisplayName("EasyResourcesLabelLocator Unit Tests")
class EasyResourcesLabelLocatorTest {

    @TempDir
    Path tempDir;

    private EasyResourcesLabelLocator labelLocator;

    @BeforeEach
    void setUp() {
        labelLocator = new EasyResourcesLabelLocator();
    }

    // -----------------------------------------------------------------------
    // Getters / Setters
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("setLocation/getLocation should round-trip the value")
    void testGetAndSetLocation() {
        labelLocator.setLocation("/some/path");
        assertEquals("/some/path", labelLocator.getLocation());
    }

    @Test
    @DisplayName("setName/getName should round-trip the value")
    void testGetAndSetName() {
        labelLocator.setName("labels");
        assertEquals("labels", labelLocator.getName());
    }

    // -----------------------------------------------------------------------
    // getCharset
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("getCharset() should always return 'UTF-8'")
    void testGetCharsetReturnsUtf8() {
        assertEquals("UTF-8", labelLocator.getCharset());
    }

    // -----------------------------------------------------------------------
    // locate() — null locale (default file)
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("locate(null) should return an InputStream when <name>.properties exists")
    void testLocateReturnsStreamForExistingDefaultLabels() throws IOException {
        // given
        Files.writeString(tempDir.resolve("labels.properties"), "key=value", StandardCharsets.UTF_8);
        labelLocator.setLocation(tempDir.toString());
        labelLocator.setName("labels");

        // when
        final InputStream stream = labelLocator.locate(null);

        // then
        assertNotNull(stream, "Stream should not be null for existing labels file");
        stream.close();
    }

    @Test
    @DisplayName("locate(null) should return null when <name>.properties does not exist")
    void testLocateReturnsNullForNonExistingFile() {
        // given
        labelLocator.setLocation(tempDir.toString());
        labelLocator.setName("nonexistent");

        // when / then
        assertNull(labelLocator.locate(null), "Stream should be null for non-existing labels file");
    }

    @Test
    @DisplayName("locate(null) should still work when location has a trailing slash")
    void testLocateWithTrailingSlashInLocation() throws IOException {
        // given
        Files.writeString(tempDir.resolve("labels.properties"), "key=value", StandardCharsets.UTF_8);
        labelLocator.setLocation(tempDir + "/");
        labelLocator.setName("labels");

        // when
        final InputStream stream = labelLocator.locate(null);

        // then
        assertNotNull(stream, "Stream should not be null even when location has trailing slash");
        stream.close();
    }

    // -----------------------------------------------------------------------
    // locate() — locale-specific files (parameterised)
    // -----------------------------------------------------------------------

    @ParameterizedTest(name = "[{index}] locale={0} → file=''{1}''")
    @MethodSource("localeFileProvider")
    @DisplayName("locate(locale) should return InputStream for locale-specific properties file")
    void testLocateReturnsStreamForLocaleSpecificLabels(Locale locale, String expectedFileName) throws IOException {
        // given
        Files.writeString(tempDir.resolve(expectedFileName), "key=value", StandardCharsets.UTF_8);
        labelLocator.setLocation(tempDir.toString());
        labelLocator.setName("labels");

        // when
        final InputStream stream = labelLocator.locate(locale);

        // then
        assertNotNull(stream, "Stream should not be null for locale " + locale);
        stream.close();
    }

    static Stream<Arguments> localeFileProvider() {
        return Stream.of(
                Arguments.of(Locale.US,          "labels_en_US.properties"),
                Arguments.of(Locale.GERMANY,     "labels_de_DE.properties"),
                Arguments.of(Locale.FRENCH,      "labels_fr.properties"),
                Arguments.of(Locale.SIMPLIFIED_CHINESE, "labels_zh_CN.properties")
        );
    }

    @ParameterizedTest(name = "[{index}] locale={0} → file must not be found")
    @MethodSource("missingLocaleFileProvider")
    @DisplayName("locate(locale) should return null when locale-specific file is absent")
    void testLocateReturnsNullForMissingLocaleSpecificFile(Locale locale) {
        // given – no locale-specific file created
        labelLocator.setLocation(tempDir.toString());
        labelLocator.setName("labels");

        // when / then
        assertNull(labelLocator.locate(locale),
                "Stream should be null when locale-specific file is absent");
    }

    static Stream<Arguments> missingLocaleFileProvider() {
        return Stream.of(
                Arguments.of(Locale.US),
                Arguments.of(Locale.GERMANY),
                Arguments.of(Locale.JAPAN)
        );
    }

    // -----------------------------------------------------------------------
    // equals / hashCode
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("two locators with same location and name should be equal and have same hashCode")
    void testEqualsAndHashCode() {
        final EasyResourcesLabelLocator other = new EasyResourcesLabelLocator();
        labelLocator.setLocation("/path");
        labelLocator.setName("labels");
        other.setLocation("/path");
        other.setName("labels");

        assertEquals(labelLocator, other, "Locators with same location and name should be equal");
        assertEquals(labelLocator.hashCode(), other.hashCode(), "Hash codes should be equal for equal locators");
    }

    @Test
    @DisplayName("a locator should equal itself (reflexivity)")
    void testSelfEquality() {
        labelLocator.setLocation("/path");
        labelLocator.setName("labels");
        assertEquals(labelLocator, labelLocator, "A locator should equal itself");
    }

    @Test
    @DisplayName("a locator should not equal null")
    void testNotEqualsNull() {
        labelLocator.setLocation("/path");
        labelLocator.setName("labels");
        assertNotEquals(null, labelLocator, "A locator should not equal null");
    }

    @ParameterizedTest(name = "[{index}] location=''{0}'', name=''{1}'' → not equal to (/path, labels)")
    @MethodSource("inequalityProvider")
    @DisplayName("locators with different location or name should not be equal")
    void testNotEqualsWhenFieldsDiffer(String location, String name) {
        final EasyResourcesLabelLocator other = new EasyResourcesLabelLocator();
        labelLocator.setLocation("/path");
        labelLocator.setName("labels");
        other.setLocation(location);
        other.setName(name);

        assertNotEquals(labelLocator, other, "Locators should not be equal when location or name differs");
    }

    static Stream<Arguments> inequalityProvider() {
        return Stream.of(
                Arguments.of("/path2",  "labels"),   // different location
                Arguments.of("/path",   "other"),    // different name
                Arguments.of("/path2",  "other")     // both different
        );
    }

    @Test
    @DisplayName("locate() finds nothing after the extension is uninstalled, and the labels again when it is back")
    void testLocateOnlyWhenActive() throws IOException {
        Files.writeString(tempDir.resolve("labels.properties"), "key=value");
        labelLocator.setLocation(tempDir.toString());
        labelLocator.setName("labels");

        labelLocator.setActive(false);
        assertNull(labelLocator.locate(null));

        labelLocator.setActive(true);
        try (InputStream stream = labelLocator.locate(null)) {
            assertNotNull(stream);
        }
    }
}
