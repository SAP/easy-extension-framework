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
import org.mockito.InOrder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * An installation must not succeed if its types could not be created, and each node must forget what it knew before.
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
        final EasyExtensionEasyTypeTaskProcessor processor = processor(typeSystemService, cacheRegion);

        final var exception = assertThrows(EasyExtensionTaskProcessingException.class, () -> processor.processTask(mock(EasyExtensionTaskModel.class)));

        assertEquals("no index", exception.getMessage());
        verify(cacheRegion).clearCache();
    }

    /** Only the master clears the caches after an installation, so the other nodes kept items without the new attribute. */
    @Test
    void processTask_eachNode_forgetsItemsWithoutTheNewAttribute() throws Exception {
        Files.writeString(directory.resolve("easytypes.json"), "{}");
        final EasyTypeSystemService typeSystemService = mock(EasyTypeSystemService.class);
        final CacheRegion items = mock(CacheRegion.class);
        final CacheRegion queries = mock(CacheRegion.class);
        final EasyExtensionEasyTypeTaskProcessor processor = processor(typeSystemService, mock(CacheRegion.class));
        processor.setCacheRegions(List.of(items, queries));

        processor.processTask(mock(EasyExtensionTaskModel.class));

        final InOrder order = inOrder(typeSystemService, items, queries);
        order.verify(typeSystemService).createOrUpdateEasyTypes(any());
        order.verify(items).clearCache();
        order.verify(queries).clearCache();
    }

    @Test
    void processTask_extensionWithoutTypes_keepsTheCache() {
        final CacheRegion items = mock(CacheRegion.class);
        final EasyExtensionEasyTypeTaskProcessor processor = processor(mock(EasyTypeSystemService.class), mock(CacheRegion.class));
        processor.setCacheRegions(List.of(items));

        processor.processTask(mock(EasyExtensionTaskModel.class));

        verify(items, never()).clearCache();
    }

    private EasyExtensionEasyTypeTaskProcessor processor(final EasyTypeSystemService typeSystemService, final CacheRegion typeCache) {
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
        processor.setTypesystemCacheRegion(typeCache);
        return processor;
    }
}
