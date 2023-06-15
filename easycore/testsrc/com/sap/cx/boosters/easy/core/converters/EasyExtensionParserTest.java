package com.sap.cx.boosters.easy.core.converters;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import de.hybris.bootstrap.annotations.UnitTest;
import org.apache.groovy.util.Maps;
import org.fest.util.Collections;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@UnitTest
public class EasyExtensionParserTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionParserTest.class);

    @Test
    public void convertToJSON() {
        EasyExtension extension = getEasyExtension();

        ObjectMapper mapper = new ObjectMapper();
        try {
            mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
            String jsonString = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(extension);
            assertNotNull(jsonString);
            LOG.info("Easy JSON is: {}", jsonString);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static EasyExtension getEasyExtension() {
        Object version = Map.of(EasyCoreConstants.AVAILABLE, "0.0.1");
        Object easyVersion = Map.of(EasyCoreConstants.AVAILABLE, "0.2");
        return EasyExtension.instance().withGroupId("com.sap.cx.boosters.easy")
                .withId("easy-extension-demo").withName("Easy Extension Sample")
                .withVersion(version)
                .withEasyVersion(easyVersion)
                .withDescription("The sample easy extension for demo")
                .withDocumentation("https://www.sap.com/easy/extension/documentation.html")
                .withRequires(Maps.of(EasyCoreConstants.EASY, Collections.set("demo", "helloworld")
                        , EasyCoreConstants.COMMERCE, Collections.set("commerceservices", "cms2")))
                .withAuthors(Collections.set("Amit Panwar", "Yannick Robin"))
                .withTags(Collections.set("easy", "samples"))
                .withVendor("SAP")
                .withThumbnail("https://www.sap.com/easy/extension/documentation.png");
    }

    private static EasyExtension getEasyExtension2() {
        Object version = "0.0.1";
        Object easyVersion = "0.2";
        return EasyExtension.instance().withGroupId("com.sap.cx.boosters.easy")
                .withId("easy-extension-demo").withName("Easy Extension Sample")
                .withVersion(version)
                .withEasyVersion(easyVersion)
                .withDescription("The sample easy extension for demo")
                .withDocumentation("https://www.sap.com/easy/extension/documentation.html")
                .withRequires(Maps.of(EasyCoreConstants.EASY, Collections.set("demo", "helloworld")
                        , EasyCoreConstants.COMMERCE, Collections.set("commerceservices", "cms2")))
                .withAuthors(Collections.set("Amit Panwar", "Yannick Robin"))
                .withTags(Collections.set("easy", "samples"))
                .withVendor("SAP")
                .withThumbnail("https://www.sap.com/easy/extension/documentation.png");
    }

    @Test
    public void convertFromJSON() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY);
        EasyExtension easyExtension = mapper.readValue(this.getClass().getResource("/easycore/test/parser/easy-test.json"), EasyExtension.class);
        assertNotNull(easyExtension);
        assertEquals(getEasyExtension(), easyExtension);
        assertEquals(getEasyExtension().getGroupId(), easyExtension.getGroupId());
        assertEquals(getEasyExtension().getId(), easyExtension.getId());
        assertEquals(getEasyExtension().getName(), easyExtension.getName());
        assertEquals(getEasyExtension().getDescription(), easyExtension.getDescription());
        assertEquals(getEasyExtension().getVendor(), easyExtension.getVendor());
        assertEquals(getEasyExtension().getVersion(), easyExtension.getVersion());
        assertEquals(getEasyExtension().getEasyVersion(), easyExtension.getEasyVersion());
        assertEquals(getEasyExtension().getRequires(), easyExtension.getRequires());
        assertEquals(getEasyExtension().getAuthors(), easyExtension.getAuthors());
        assertEquals(getEasyExtension().getTags(), easyExtension.getTags());
        assertEquals(getEasyExtension().getThumbnail(), easyExtension.getThumbnail());
    }

    @Test
    public void convertFromJSON2() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY);
        EasyExtension easyExtension = mapper.readValue(this.getClass().getResource("/easycore/test/parser/easy-test-2.json"), EasyExtension.class);
        assertNotNull(easyExtension);
        assertEquals(getEasyExtension2(), easyExtension);
        assertEquals(getEasyExtension2().getGroupId(), easyExtension.getGroupId());
        assertEquals(getEasyExtension2().getId(), easyExtension.getId());
        assertEquals(getEasyExtension2().getName(), easyExtension.getName());
        assertEquals(getEasyExtension2().getDescription(), easyExtension.getDescription());
        assertEquals(getEasyExtension2().getVendor(), easyExtension.getVendor());
        assertEquals(getEasyExtension2().getVersion(), easyExtension.getVersion());
        assertEquals(getEasyExtension2().getEasyVersion(), easyExtension.getEasyVersion());
        assertEquals(getEasyExtension2().getRequires(), easyExtension.getRequires());
        assertEquals(getEasyExtension2().getAuthors(), easyExtension.getAuthors());
        assertEquals(getEasyExtension2().getTags(), easyExtension.getTags());
        assertEquals(getEasyExtension2().getThumbnail(), easyExtension.getThumbnail());
    }

}
