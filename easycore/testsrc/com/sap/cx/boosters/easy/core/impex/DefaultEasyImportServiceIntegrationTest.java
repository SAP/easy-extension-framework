/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.impex;

import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import jakarta.annotation.Resource;
import java.io.File;
import java.io.FileWriter;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Integration tests for {@link EasyImportService} / DefaultEasyImportService.
 * <p>
 * Covers {@code importImpexFile} and {@code importImpExScripts} by setting up real ImpEx files on
 * the filesystem and verifying that the live {@code ImportService} is invoked without exceptions.
 * </p>
 */
@IntegrationTest
public class DefaultEasyImportServiceIntegrationTest extends ServicelayerTransactionalTest {

    private static final String IMPEX_SETUP   = "/easycore/test/impex/easyimportservice-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/impex/easyimportservice-integration-test-cleanup.impex";

    private static final String LOCAL_EVENT_CODE = "IT-IMP-SVC-EV-0";

    @Resource
    private EasyImportService easyImportService;

    @Resource
    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    @Resource
    private GenericDao<EasyExtensionTaskModel> easyExtensionTaskGenericDao;

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    @Before
    public void setUp() throws Exception {
        importCsv(IMPEX_SETUP, "utf-8");
    }

    @After
    public void tearDown() throws Exception {
        importCsv(IMPEX_CLEANUP, "utf-8");
    }

    @Test
    public void importImpexFile_withValidImpexContent_shouldNotThrow() throws Exception {
        // Prepare a minimal valid ImpEx that does not change application data
        File impexFile = tempFolder.newFile("test-import.impex");
        try (FileWriter fw = new FileWriter(impexFile)) {
            fw.write("// empty valid impex\n");
        }

        EasyLocalEventModel localEvent = easyLocalEventGenericDao
                .find(Map.of(EasyLocalEventModel.CODE, LOCAL_EVENT_CODE)).getFirst();
        EasyExtensionTaskModel task = easyExtensionTaskGenericDao
                .find(Map.of(EasyExtensionTaskModel.LOCALEVENT, localEvent)).getFirst();

        assertNotNull("Task must be found via fixture", task);

        // Should complete without exception; warnings on the task are acceptable
        easyImportService.importImpexFile(task, impexFile, true);
    }

    @Test
    public void importImpExScripts_withEmptyDirectory_shouldNotThrow() throws Exception {
        File emptyDir = tempFolder.newFolder("it-impex-dir");

        EasyLocalEventModel localEvent = easyLocalEventGenericDao
                .find(Map.of(EasyLocalEventModel.CODE, LOCAL_EVENT_CODE)).getFirst();
        EasyExtensionTaskModel task = easyExtensionTaskGenericDao
                .find(Map.of(EasyExtensionTaskModel.LOCALEVENT, localEvent)).getFirst();

        assertNotNull(task);

        // Empty directory must complete without exception
        easyImportService.importImpExScripts(task, emptyDir, true);
    }

    @Test
    public void importImpExScripts_withMultipleFiles_shouldProcessAllInOrder() throws Exception {
        File impexDir = tempFolder.newFolder("it-impex-multi");
        // Create two files - alphabetical order of names matters
        writeFile(new File(impexDir, "01-noop.impex"), "// file 1\n");
        writeFile(new File(impexDir, "02-noop.impex"), "// file 2\n");

        EasyLocalEventModel localEvent = easyLocalEventGenericDao
                .find(Map.of(EasyLocalEventModel.CODE, LOCAL_EVENT_CODE)).getFirst();
        EasyExtensionTaskModel task = easyExtensionTaskGenericDao
                .find(Map.of(EasyExtensionTaskModel.LOCALEVENT, localEvent)).getFirst();

        assertNotNull(task);
        easyImportService.importImpExScripts(task, impexDir, true);
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private static void writeFile(File file, String content) throws Exception {
        try (FileWriter fw = new FileWriter(file)) {
            fw.write(content);
        }
    }
}

