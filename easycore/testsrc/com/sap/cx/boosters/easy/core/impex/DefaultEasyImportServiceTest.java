/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.impex;

import com.sap.cx.boosters.easy.core.configuration.service.EasyConfigurationService;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.impex.impl.DefaultEasyImportService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.impex.ImportConfig;
import de.hybris.platform.servicelayer.impex.ImportResult;
import de.hybris.platform.servicelayer.impex.ImportService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Answers;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
class DefaultEasyImportServiceTest {

    @TempDir
    private Path directory;

    @Test
    void importImpexFile_eachConfigurationValueIsOneLine() throws Exception {
        final Map<String, Object> configuration = new LinkedHashMap<>();
        configuration.put("text", "one\ntwo\r\nthree\rfour");
        configuration.put("second\nkey", 5);
        configuration.put("plain", "a;b");
        final EasyConfigurationService easyConfigurationService = mock(EasyConfigurationService.class);
        when(easyConfigurationService.getConfigurationForExtension(any())).thenReturn(configuration);
        final ConfigurationService configurationService = mock(ConfigurationService.class, Answers.RETURNS_DEEP_STUBS);
        when(configurationService.getConfiguration().getString(anyString(), anyString())).thenReturn("1");
        final ImportService importService = mock(ImportService.class);
        final List<String> lines = new ArrayList<>();
        when(importService.importData(any(ImportConfig.class))).thenAnswer(call -> {
            lines.addAll(read(call.getArgument(0)));
            return mock(ImportResult.class);
        });
        final DefaultEasyImportService service = new DefaultEasyImportService();
        service.setEasyConfigurationService(easyConfigurationService);
        service.setConfigurationService(configurationService);
        service.setImportService(importService);
        service.setEasyCoreHelper(mock(EasyCoreHelper.class));
        service.setEasyLogger(mock(EasyLogger.class));
        final Path file = Files.writeString(directory.resolve("01.impex"), "# end");

        service.importImpexFile(mock(EasyExtensionTaskModel.class, Answers.RETURNS_DEEP_STUBS), file.toFile(), false);

        assertEquals(List.of("$easy-config.text=one two three four", "$easy-config.second key=5", "$easy-config.plain=a;b"),
                lines.stream().filter(line -> !line.startsWith("$extensionPath") && !line.startsWith("#") && !line.isEmpty()).toList());
    }

    /**
     * The resource only gives its text to the platform.
     */
    private static List<String> read(final ImportConfig config) throws Exception {
        for (final Field field : config.getScript().getClass().getDeclaredFields()) {
            if (InputStream.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                return new String(((InputStream) field.get(config.getScript())).readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            }
        }
        throw new IllegalStateException("The resource has no stream");
    }
}
