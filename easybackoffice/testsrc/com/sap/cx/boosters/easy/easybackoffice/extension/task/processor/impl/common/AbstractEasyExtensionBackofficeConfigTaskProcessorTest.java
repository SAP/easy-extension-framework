/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.easybackoffice.extension.task.utils.BackofficeEasyExtensionTaskUtil;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.event.EventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AbstractEasyExtensionBackofficeConfigTaskProcessor}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("AbstractEasyExtensionBackofficeConfigTaskProcessor Unit Tests")
class AbstractEasyExtensionBackofficeConfigTaskProcessorTest {

    /** Minimal concrete subclass for testing the abstract class. */
    private static class TestableProcessor extends AbstractEasyExtensionBackofficeConfigTaskProcessor {
        boolean processForBackofficeCalled = false;

        @Override
        protected void processTaskForBackoffice(EasyExtensionTaskModel task) {
            processForBackofficeCalled = true;
        }
    }

    private TestableProcessor processor;

    @Mock
    private BackofficeEasyExtensionTaskUtil backofficeEasyExtensionTaskUtil;

    @Mock
    private EventService eventService;

    @Mock
    private EasyLogger easyLogger;

    @BeforeEach
    void setUp() {
        processor = new TestableProcessor();
        processor.setBackofficeEasyExtensionTaskUtil(backofficeEasyExtensionTaskUtil);
        processor.setEventService(eventService);
        processor.setEasyLogger(easyLogger);
    }

    @Test
    @DisplayName("processTask() should skip backoffice processing and log when backoffice is not available")
    void testProcessTask_skipsBackofficeProcessing_whenBackofficeNotAvailable() {
        // given
        when(backofficeEasyExtensionTaskUtil.isBackofficeContextAvailable()).thenReturn(false);

        final EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        doReturn(localEvent).when(task).getLocalEvent();
        doReturn(EasyExtensionTaskType.BACKOFFICECONFIGUPDATE).when(task).getType();

        // when
        processor.processTask(task);

        // then - processTaskForBackoffice should NOT be called
        assertFalse(processor.processForBackofficeCalled,
                "processTaskForBackoffice should not be called when backoffice is unavailable");
        verify(easyLogger).logMessage(eq(localEvent), any(), contains("Backoffice is disabled"));
    }

    @Test
    @DisplayName("processTask() should invoke backoffice processing when backoffice is available")
    void testProcessTask_invokesBackofficeProcessing_whenBackofficeAvailable() {
        // given
        when(backofficeEasyExtensionTaskUtil.isBackofficeContextAvailable()).thenReturn(true);

        final EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);

        // when
        processor.processTask(task);

        // then - processTaskForBackoffice should be called
        assertTrue(processor.processForBackofficeCalled,
                "processTaskForBackoffice should be called when backoffice is available");
    }

    @Test
    @DisplayName("processTask() should not publish any events when backoffice is not available")
    void testProcessTask_doesNotPublishEvent_whenBackofficeNotAvailable() {
        // given
        when(backofficeEasyExtensionTaskUtil.isBackofficeContextAvailable()).thenReturn(false);

        final EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        doReturn(localEvent).when(task).getLocalEvent();
        doReturn(EasyExtensionTaskType.BACKOFFICECONFIGUPDATE).when(task).getType();

        // when
        processor.processTask(task);

        // then
        verifyNoInteractions(eventService);
    }
}
