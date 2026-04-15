package com.sap.cx.boosters.easy.core.parser;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@UnitTest
class EasyExtensionParserTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionParserTest.class);

    // -------------------------------------------------------------------------
    // Fixture builders
    // -------------------------------------------------------------------------

    /** Version fields as Maps (structured/object form used in easy-test.json) */
    private static EasyExtension extensionWithMapVersions() {
        return EasyExtension.instance()
                .withGroupId("com.sap.cx.boosters.easy")
                .withId("easy-extension-demo")
                .withName("Easy Extension Sample")
                .withVersion(Map.of(EasyCoreConstants.AVAILABLE, "0.0.1"))
                .withEasyVersion(Map.of(EasyCoreConstants.AVAILABLE, "0.2"))
                .withDescription("The sample easy extension for demo")
                .withDocumentation("https://www.sap.com/easy/extension/documentation.html")
                .withRequires(Map.of(
                        EasyCoreConstants.EASY,     Set.of("demo", "helloworld"),
                        EasyCoreConstants.COMMERCE, Set.of("commerceservices", "cms2")))
                .withAuthors(Set.of("Amit Panwar", "Yannick Robin"))
                .withTags(Set.of("easy", "samples"))
                .withVendor("SAP")
                .withThumbnail("https://www.sap.com/easy/extension/documentation.png");
    }

    /** Version fields as plain Strings (scalar form used in easy-test-2.json) */
    private static EasyExtension extensionWithStringVersions() {
        return EasyExtension.instance()
                .withGroupId("com.sap.cx.boosters.easy")
                .withId("easy-extension-demo")
                .withName("Easy Extension Sample")
                .withVersion("0.0.1")
                .withEasyVersion("0.2")
                .withDescription("The sample easy extension for demo")
                .withDocumentation("https://www.sap.com/easy/extension/documentation.html")
                .withRequires(Map.of(
                        EasyCoreConstants.EASY,     Set.of("demo", "helloworld"),
                        EasyCoreConstants.COMMERCE, Set.of("commerceservices", "cms2")))
                .withAuthors(Set.of("Amit Panwar", "Yannick Robin"))
                .withTags(Set.of("easy", "samples"))
                .withVendor("SAP")
                .withThumbnail("https://www.sap.com/easy/extension/documentation.png");
    }

    // -------------------------------------------------------------------------
    // convertToJSON
    // -------------------------------------------------------------------------

    static Stream<Arguments> convertToJsonParameters() {
        return Stream.of(
                Arguments.of("map-version extension",    extensionWithMapVersions()),
                Arguments.of("string-version extension", extensionWithStringVersions())
        );
    }

    @ParameterizedTest(name = "convertToJSON [{index}] {0}")
    @MethodSource("convertToJsonParameters")
    void convertToJSON(final String description, final EasyExtension extension) throws JsonProcessingException {
        final ObjectMapper mapper = new ObjectMapper();
        mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        final String jsonString = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(extension);
        assertNotNull(jsonString, "Serialized JSON must not be null for: " + description);
        LOG.info("Easy JSON for '{}': {}", description, jsonString);
    }

    // -------------------------------------------------------------------------
    // convertFromJSON
    // -------------------------------------------------------------------------

    static Stream<Arguments> convertFromJsonParameters() {
        return Stream.of(
                Arguments.of("easy-test.json (map versions)",    "/easycore/test/parser/easy-test.json",   extensionWithMapVersions()),
                Arguments.of("easy-test-2.json (string versions)", "/easycore/test/parser/easy-test-2.json", extensionWithStringVersions())
        );
    }

    @ParameterizedTest(name = "convertFromJSON [{index}] {0}")
    @MethodSource("convertFromJsonParameters")
    void convertFromJSON(final String description,
                                final String jsonResource,
                                final EasyExtension expected) throws IOException {
        final ObjectMapper mapper = new ObjectMapper();
        mapper.enable(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY);

        final EasyExtension actual = mapper.readValue(getClass().getResource(jsonResource), EasyExtension.class);

        assertNotNull(actual, "Parsed extension must not be null for: " + description);
        assertEquals(expected,                  actual,                  "Full extension equality failed for: "  + description);
        assertEquals(expected.getGroupId(),     actual.getGroupId(),     "groupId mismatch for: "      + description);
        assertEquals(expected.getId(),          actual.getId(),          "id mismatch for: "           + description);
        assertEquals(expected.getName(),        actual.getName(),        "name mismatch for: "         + description);
        assertEquals(expected.getDescription(), actual.getDescription(), "description mismatch for: "  + description);
        assertEquals(expected.getVendor(),      actual.getVendor(),      "vendor mismatch for: "       + description);
        assertEquals(expected.getVersion(),     actual.getVersion(),     "version mismatch for: "      + description);
        assertEquals(expected.getEasyVersion(), actual.getEasyVersion(), "easyVersion mismatch for: "  + description);
        assertEquals(expected.getRequires(),    actual.getRequires(),    "requires mismatch for: "     + description);
        assertEquals(expected.getAuthors(),     actual.getAuthors(),     "authors mismatch for: "      + description);
        assertEquals(expected.getTags(),        actual.getTags(),        "tags mismatch for: "         + description);
        assertEquals(expected.getThumbnail(),   actual.getThumbnail(),   "thumbnail mismatch for: "    + description);
    }

}
