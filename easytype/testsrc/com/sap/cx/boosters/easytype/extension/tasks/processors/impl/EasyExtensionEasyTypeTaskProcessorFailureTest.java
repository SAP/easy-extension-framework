/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.regioncache.region.CacheRegion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * An installation must not succeed if its types could not be created.
 */
@UnitTest
class EasyExtensionEasyTypeTaskProcessorFailureTest {

    @TempDir
    private Path directory;

    @Test
    void processTask_typesFail_taskFails() throws Exception {
        Files.writeString(directory.resolve("easytypes.json"), "{}");
        final EasyTypeSystemService typeSystemService = mock(EasyTypeSystemService.class);
        doThrow(new IllegalStateException("no index")).when(typeSystemService).createOrUpdateEasyTypes(any());
        final CacheRegion cacheRegion = mock(CacheRegion.class);
        final EasyExtensionEasyTypeTaskProcessor processor = new EasyExtensionEasyTypeTaskProcessor() {
            @Override
            protected EasyExtensionModel getExtension(final EasyExtensionTaskModel task) {
                return mock(EasyExtensionModel.class);
            }

            @Override
            protected EasyRepositoryModel getRepository(final EasyExtensionTaskModel task) {
                return mock(EasyRepositoryModel.class);
            }

            @Override
            protected String getExtensionDirectory(final EasyExtensionTaskModel task) {
                return directory.toString();
            }

            @Override
            protected String getGroovyResourcePath(final EasyExtensionTaskModel task) {
                return "";
            }
        };
        processor.setEasyLogger(mock(EasyLogger.class));
        processor.setEasyTypeSystemService(typeSystemService);
        processor.setTypesystemCacheRegion(cacheRegion);

        final var exception = assertThrows(EasyExtensionTaskProcessingException.class, () -> processor.processTask(mock(EasyExtensionTaskModel.class)));

        assertEquals("no index", exception.getMessage());
        verify(cacheRegion).clearCache();
    }
}
