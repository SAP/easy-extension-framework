/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.impex;

import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.testframework.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import jakarta.annotation.Resource;
import java.io.File;
import java.io.FileWriter;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Integration tests for {@link EasyImportService} / DefaultEasyImportService.
 * <p>
 * Covers {@code importImpexFile} and {@code importImpExScripts} by setting up real ImpEx files on
 * the filesystem and verifying that the live {@code ImportService} is invoked without exceptions.
 * </p>
 */
@IntegrationTest
@Transactional
class DefaultEasyImportServiceIntegrationTest extends ServicelayerJUnit5BaseTest {

    private static final String IMPEX_SETUP      = "/easycore/test/impex/easyimportservice-integration-test.impex";
    private static final String IMPEX_CLEANUP    = "/easycore/test/impex/easyimportservice-integration-test-cleanup.impex";
    private static final String LOCAL_EVENT_CODE = "IT-IMP-SVC-EV-0";

    @TempDir
    Path tempDir;

    @Resource
    private EasyImportService easyImportService;

    @Resource
    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    @Resource
    private GenericDao<EasyExtensionTaskModel> easyExtensionTaskGenericDao;

    @Resource
    private ImportService importService;

    @BeforeEach
    void setUp() {
        importService.importData(new ClasspathImpExResource(IMPEX_SETUP, "utf-8"));
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
    }

    // -------------------------------------------------------------------------
    // importImpexFile
    // -------------------------------------------------------------------------

    static Stream<Arguments> importImpexFileParameters() {
        return Stream.of(
                Arguments.of("valid minimal impex comment", "// empty valid impex\n")
        );
    }

    @ParameterizedTest(name = "importImpexFile [{index}] {0}")
    @MethodSource("importImpexFileParameters")
    void importImpexFile(final String description, final String impexContent) throws Exception {
        final File impexFile = tempDir.resolve("test-import.impex").toFile();
        writeFile(impexFile, impexContent);

        final EasyExtensionTaskModel task = resolveTask();
        assertNotNull(task, "Task must be found via fixture");

        assertDoesNotThrow(() -> easyImportService.importImpexFile(task, impexFile, true),
                "importImpexFile must not throw for: " + description);
    }

    // -------------------------------------------------------------------------
    // importImpExScripts
    // -------------------------------------------------------------------------

    /**
     * Each row: (description, list of (filename → content) entries to pre-create in the dir)
     * An empty list simulates an empty directory.
     */
    static Stream<Arguments> importImpExScriptsParameters() {
        return Stream.of(
                Arguments.of("empty directory",        List.of()),
                Arguments.of("multiple ordered files", List.of(
                        Map.entry("01-noop.impex", "// file 1\n"),
                        Map.entry("02-noop.impex", "// file 2\n")
                ))
        );
    }

    @ParameterizedTest(name = "importImpExScripts [{index}] {0}")
    @MethodSource("importImpExScriptsParameters")
    void importImpExScripts(final String description,
                                   final List<Map.Entry<String, String>> files) throws Exception {
        final File impexDir = tempDir.resolve("it-impex-" + description.replaceAll("\\s+", "-")).toFile();
        if (!impexDir.mkdirs() && !impexDir.isDirectory()) {
            throw new IllegalStateException("Failed to create temp directory: " + impexDir);
        }
        for (final Map.Entry<String, String> entry : files) {
            writeFile(new File(impexDir, entry.getKey()), entry.getValue());
        }

        final EasyExtensionTaskModel task = resolveTask();
        assertNotNull(task, "Task must be found via fixture");

        assertDoesNotThrow(() -> easyImportService.importImpExScripts(task, impexDir, true),
                "importImpExScripts must not throw for: " + description);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private EasyExtensionTaskModel resolveTask() {
        final EasyLocalEventModel localEvent = easyLocalEventGenericDao
                .find(Map.of(EasyLocalEventModel.CODE, LOCAL_EVENT_CODE)).getFirst();
        return easyExtensionTaskGenericDao
                .find(Map.of(EasyExtensionTaskModel.LOCALEVENT, localEvent)).getFirst();
    }

    private static void writeFile(final File file, final String content) throws Exception {
        try (FileWriter fw = new FileWriter(file)) {
            fw.write(content);
        }
    }
}

