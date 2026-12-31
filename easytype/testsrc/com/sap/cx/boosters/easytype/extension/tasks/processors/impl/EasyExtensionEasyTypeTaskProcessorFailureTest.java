/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.helper.EasyHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.servicelayer.model.ModelService;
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
import static org.mockito.Mockito.when;

/**
 * An installation must not succeed if its types could not be created, and each node must forget what it knew before.
 */
@UnitTest
class EasyExtensionEasyTypeTaskProcessorFailureTest {

    @TempDir
    private Path directory;

    private final EasyExtensionModel extension = mock(EasyExtensionModel.class);

    private final EasyHelper easyHelper = mock(EasyHelper.class);

    private EasyEventTypeEnum eventType = EasyEventTypeEnum.INSTALL_EXTENSION;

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
        order.verify(typeSystemService).refreshAttributes(directory.resolve("easytypes.json"));
    }

    @Test
    void processTask_extensionWithoutTypes_keepsTheCache() {
        final CacheRegion items = mock(CacheRegion.class);
        final EasyExtensionEasyTypeTaskProcessor processor = processor(mock(EasyTypeSystemService.class), mock(CacheRegion.class));
        processor.setCacheRegions(List.of(items));

        processor.processTask(mock(EasyExtensionTaskModel.class));

        verify(items, never()).clearCache();
    }

    @Test
    void processTask_uninstallation_onlyRemovesDynamicAttributesAndRelations() throws Exception {
        final Path types = Files.writeString(directory.resolve("easytypes.json"), "{}");
        eventType = EasyEventTypeEnum.UNINSTALL_EXTENSION;
        final EasyTypeSystemService typeSystemService = mock(EasyTypeSystemService.class);
        final CacheRegion typeCache = mock(CacheRegion.class);

        processor(typeSystemService, typeCache).processTask(mock(EasyExtensionTaskModel.class));

        verify(typeSystemService).removeUnusedDynamicAttributes(types, null);
        verify(typeSystemService).removeUnusedRelations(types, null);
        verify(typeSystemService, never()).createOrUpdateEasyTypes(any());
        // Only one node removes the attribute, but the models of each node must forget it
        final InOrder order = inOrder(typeCache, typeSystemService);
        order.verify(typeCache).clearCache();
        order.verify(typeSystemService).refreshAttributes(types);
    }

    @Test
    void processTask_update_removesWhatTheInstalledVersionHadBefore(@TempDir final Path installedDirectory) throws Exception {
        final Path installed = Files.writeString(installedDirectory.resolve("easytypes.json"), "{}");
        eventType = EasyEventTypeEnum.INSTALL_EXTENSION;
        when(extension.getInstalled()).thenReturn(true);
        when(easyHelper.getInstallationDirectory(extension)).thenReturn(installedDirectory.toString());
        final EasyTypeSystemService typeSystemService = mock(EasyTypeSystemService.class);

        // The new version has no file at all
        processor(typeSystemService, mock(CacheRegion.class)).processTask(mock(EasyExtensionTaskModel.class));

        verify(typeSystemService).removeUnusedDynamicAttributes(installed, directory.resolve("easytypes.json"));
        verify(typeSystemService).removeUnusedRelations(installed, directory.resolve("easytypes.json"));
        verify(typeSystemService, never()).createOrUpdateEasyTypes(any());
    }

    @Test
    void undo_firstInstallation_removesItsDynamicAttributesAndRelations() throws Exception {
        final Path failed = Files.writeString(directory.resolve("easytypes.json"), "{}");
        final EasyTypeSystemService typeSystemService = mock(EasyTypeSystemService.class);

        processor(typeSystemService, mock(CacheRegion.class)).undo(mock(EasyExtensionTaskModel.class));

        verify(typeSystemService).removeUnusedDynamicAttributes(failed, null);
        verify(typeSystemService).removeUnusedRelations(failed, null);
        verify(typeSystemService, never()).createOrUpdateEasyTypes(any());
    }

    @Test
    void undo_update_bringsTheAttributesOfTheInstalledVersionBack(@TempDir final Path installedDirectory) throws Exception {
        final Path failed = Files.writeString(directory.resolve("easytypes.json"), "{}");
        final Path installed = Files.writeString(installedDirectory.resolve("easytypes.json"), "{}");
        when(extension.getInstalled()).thenReturn(true);
        when(easyHelper.getInstallationDirectory(extension)).thenReturn(installedDirectory.toString());
        final EasyTypeSystemService typeSystemService = mock(EasyTypeSystemService.class);

        processor(typeSystemService, mock(CacheRegion.class)).undo(mock(EasyExtensionTaskModel.class));

        final InOrder order = inOrder(typeSystemService);
        order.verify(typeSystemService).removeUnusedRelations(failed, installed);
        order.verify(typeSystemService).removeUnusedDynamicAttributes(failed, installed);
        order.verify(typeSystemService).createOrUpdateEasyTypes(installed);
    }

    private EasyExtensionEasyTypeTaskProcessor processor(final EasyTypeSystemService typeSystemService, final CacheRegion typeCache) {
        final EasyExtensionEasyTypeTaskProcessor processor = new EasyExtensionEasyTypeTaskProcessor() {
            @Override
            protected EasyExtensionModel getExtension(final EasyExtensionTaskModel task) {
                return extension;
            }

            @Override
            protected EasyEventTypeEnum getEventType(final EasyExtensionTaskModel task) {
                return eventType;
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
        processor.setEasyHelper(easyHelper);
        processor.setModelService(mock(ModelService.class));
        processor.setEasyTypeSystemService(typeSystemService);
        processor.setTypesystemCacheRegion(typeCache);
        return processor;
    }
}
