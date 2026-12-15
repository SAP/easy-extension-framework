/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.mockito.Mockito.*;

@UnitTest
class EasyExtensionCacheTaskProcessorTest {

    private EasyExtensionCacheTaskProcessor processor;

    @Mock
    private EasyLogger easyLogger;
    @Mock
    private ModelService modelService;
    @Mock
    private CacheRegion cacheRegion1;
    @Mock
    private CacheRegion cacheRegion2;

    private EasyExtensionTaskModel task;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this).close();
        processor = new EasyExtensionCacheTaskProcessor();
        processor.setCacheRegions(List.of(cacheRegion1, cacheRegion2));
        processor.setEasyLogger(easyLogger);
        processor.setModelService(modelService);

        task = mock(EasyExtensionTaskModel.class);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);

        when(task.getLocalEvent()).thenReturn(localEvent);
        when(task.getType()).thenReturn(EasyExtensionTaskType.GENERIC);
        when(localEvent.getGlobalEvent()).thenReturn(globalEvent);
        when(globalEvent.getExtension()).thenReturn(extension);
        when(extension.getId()).thenReturn("test-extension");
    }

    @Test
    void processTask_clearsAllCacheRegions() {
        processor.processTask(task);

        verify(cacheRegion1).clearCache();
        verify(cacheRegion2).clearCache();
    }

    @Test
    void processTask_logsStartAndEndMessages() {
        processor.processTask(task);

        // logMessage is called twice: before clearing (start) and after (end)
        verify(easyLogger, times(2)).logMessage(any(), any(), anyString());
    }

    @Test
    void processTask_singleCacheRegion_clearsCacheOnce() {
        processor.setCacheRegions(List.of(cacheRegion1));

        processor.processTask(task);

        verify(cacheRegion1).clearCache();
        verify(cacheRegion2, never()).clearCache();
    }

    @Test
    void processTask_noCacheRegions_doesNotFail() {
        processor.setCacheRegions(List.of());

        processor.processTask(task);

        verify(cacheRegion1, never()).clearCache();
        verify(cacheRegion2, never()).clearCache();
    }
}
