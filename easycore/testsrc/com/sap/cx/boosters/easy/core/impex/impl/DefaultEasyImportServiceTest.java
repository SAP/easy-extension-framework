/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.impex.impl;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@UnitTest
class DefaultEasyImportServiceTest {

    @Test
    void getEasyConfigurationHeader_eachValueIsOneLine() {
        final Map<String, Object> configuration = new LinkedHashMap<>();
        configuration.put("text", "one\ntwo\r\nthree\rfour");
        configuration.put("second\nkey", 5);
        configuration.put("plain", "a;b");
        configuration.put("empty", null);

        final List<String> lines = DefaultEasyImportService.getEasyConfigurationHeader(configuration).lines().map(String::trim).toList();

        assertEquals(List.of("$easy-config.text=one two three four", "$easy-config.second key=5", "$easy-config.plain=a;b", "$easy-config.empty=null"), lines);
    }

    @Test
    void withoutValues_namesTheMacro() {
        final Map<String, Object> configuration = new LinkedHashMap<>();
        configuration.put("word", "blue");
        configuration.put("words", "blue sky\nabove ");
        configuration.put("language", "en");
        configuration.put("number", 1234);
        configuration.put("empty", null);

        assertEquals("; $easy-config.word; $easy-config.words; en; 1234",
                DefaultEasyImportService.withoutValues("; blue; blue sky above; en; 1234", configuration));
    }
}
