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
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

/**
 * Unit tests for {@link AbstractEasyExtensionBackofficeConfigTaskProcessor}.
 */
@UnitTest
public class AbstractEasyExtensionBackofficeConfigTaskProcessorTest {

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

    @Before
    public void setUp() throws Exception {
        openMocks(this).close();
        processor = new TestableProcessor();
        processor.setBackofficeEasyExtensionTaskUtil(backofficeEasyExtensionTaskUtil);
        processor.setEventService(eventService);
        processor.setEasyLogger(easyLogger);
    }


    @Test
    public void testProcessTask_skipsBackofficeProcessing_whenBackofficeNotAvailable() {
        // given
        when(backofficeEasyExtensionTaskUtil.isBackofficeContextAvailable()).thenReturn(false);

        EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        doReturn(localEvent).when(task).getLocalEvent();
        doReturn(EasyExtensionTaskType.BACKOFFICECONFIGUPDATE).when(task).getType();

        // when
        processor.processTask(task);

        // then - processTaskForBackoffice should NOT be called
        assertFalse("processTaskForBackoffice should not be called when backoffice is unavailable",
                processor.processForBackofficeCalled);
        verify(easyLogger).logMessage(eq(localEvent), any(), contains("Backoffice is disabled"));
    }

    @Test
    public void testProcessTask_invokesBackofficeProcessing_whenBackofficeAvailable() {
        when(backofficeEasyExtensionTaskUtil.isBackofficeContextAvailable()).thenReturn(true);

        EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        doReturn(localEvent).when(task).getLocalEvent();
        doReturn(EasyExtensionTaskType.BACKOFFICECONFIGUPDATE).when(task).getType();

        // when
        processor.processTask(task);

        // then - processTaskForBackoffice should be called
        assertTrue("processTaskForBackoffice should be called when backoffice is available",
                processor.processForBackofficeCalled);
    }
}

