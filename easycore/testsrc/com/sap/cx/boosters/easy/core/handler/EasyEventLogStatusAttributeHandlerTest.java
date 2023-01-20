/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatus;
import com.sap.cx.boosters.easy.core.logging.eventlogs.handler.EasyEventLogStatusAttributeHandler;
import com.sap.cx.boosters.easy.core.model.EasyEventLogModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
public class EasyEventLogStatusAttributeHandlerTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyEventLogStatusAttributeHandlerTest.class);

    private DynamicAttributeHandler<EasyEventStatus, EasyEventLogModel> easyEventLogStatusAttributeHandler;

    @Before
    public void setUp() {
        easyEventLogStatusAttributeHandler = new EasyEventLogStatusAttributeHandler();
    }

    @Test
    public void testGet_BeforeDeploy() {
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        EasyEventStatus status = easyEventLogStatusAttributeHandler.get(eventLog);

        assertEquals(EasyEventStatus.UNKNOWN, status);
    }

    @Test
    public void testGet_EmptyEventsList() {
        String json = "[]";
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getEventData()).thenReturn(json);
        EasyEventStatus status = easyEventLogStatusAttributeHandler.get(eventLog);
        assertEquals(EasyEventStatus.UNKNOWN, status);
    }

    @Test
    public void testGet_JSONProcessingError() {
        String json = "dfihidnfvk";
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getEventData()).thenReturn(json);
        EasyEventStatus status = easyEventLogStatusAttributeHandler.get(eventLog);
        assertEquals(EasyEventStatus.UNKNOWN, status);
    }

    @Test
    public void testGet_NoExtensionName() {
        String json = "[{\"message\": \"Easy deployment triggered. \"}]";
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getEventData()).thenReturn(json);
        EasyEventStatus status = easyEventLogStatusAttributeHandler.get(eventLog);
        assertEquals(EasyEventStatus.IN_PROGRESS, status);
    }

    @Test
    public void testGet_ExtensionDeploymentStarted() {
        String json = "[{\"status\":\"STARTED\",\"extensionName\":\"Hello World\",\"start\":\"2022-09-10T16:24:47" +
                ".890+00:00\",\"message\":\"Deployment started.\"}]";
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getEventData()).thenReturn(json);
        EasyEventStatus status = easyEventLogStatusAttributeHandler.get(eventLog);

        assertEquals(EasyEventStatus.IN_PROGRESS, status);
    }

    @Test
    public void testGet_Error() {
        String json = "[{\"status\":\"ERROR\",\"extensionName\":\"Hello World\",\"start\":\"2022-09-10T16:24:47" +
                ".890+00:00\",\"end\":\"2022-09-10T16:24:47.890+00:00\",\"message\":\"Deployment failed.\"}]";
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getEventData()).thenReturn(json);
        EasyEventStatus status = easyEventLogStatusAttributeHandler.get(eventLog);

        assertEquals(EasyEventStatus.ERROR, status);
    }

    @Test
    public void testGet_Success() {
        String json = "[{\"status\":\"SUCCESS\",\"extensionName\":\"Hello World\",\"start\":\"2022-09-10T16:24:47.890+00:00\",\"end\":\"2022-09-10T16:24:47.890+00:00\",\"message\":\"Deployment completed.\"}]";
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getEventData()).thenReturn(json);
        EasyEventStatus status = easyEventLogStatusAttributeHandler.get(eventLog);

        assertEquals(EasyEventStatus.COMPLETED, status);
    }

    @Test
    public void testGet_AllSuccess() {
        String json = "[{\"status\":\"SUCCESS\",\"extensionName\":\"Hello World\",\"start\":\"2022-09-10T16:24:47" +
                ".890+00:00\",\"end\":\"2022-09-10T16:24:47.890+00:00\",\"message\":\"Deployment completed.\"}, " +
                "{\"status\":\"SUCCESS\",\"extensionName\":\"Easy Demo\",\"start\":\"2022-09-10T16:24:47.890+00:00\"" +
                ",\"end\":\"2022-09-10T16:24:47.890+00:00\",\"message\":\"Deployment completed.\"}]";
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getEventData()).thenReturn(json);
        EasyEventStatus status = easyEventLogStatusAttributeHandler.get(eventLog);

        assertEquals(EasyEventStatus.COMPLETED, status);
    }

    @Test
    public void testGet_HasError() {
        String json = "[{\"status\":\"SUCCESS\",\"extensionName\":\"Hello World\",\"start\":\"2022-09-10T16:24:47" +
                ".890+00:00\",\"end\":\"2022-09-10T16:24:47.890+00:00\",\"message\":\"Deployment completed.\"}, " +
                "{\"status\":\"ERROR\",\"extensionName\":\"Easy Demo\",\"start\":\"2022-09-10T16:24:47.890+00:00\"" +
                ",\"end\":\"2022-09-10T16:24:47.890+00:00\",\"message\":\"Deployment failed.\"}]";
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getEventData()).thenReturn(json);
        EasyEventStatus status = easyEventLogStatusAttributeHandler.get(eventLog);

        assertEquals(EasyEventStatus.ERROR, status);
    }

    @Test
    public void testGet_HasIncomplete() {
        String json = "[{\"status\":\"SUCCESS\",\"extensionName\":\"Hello World\",\"start\":\"2022-09-10T16:24:47" +
                ".890+00:00\",\"end\":\"2022-09-10T16:24:47.890+00:00\",\"message\":\"Deployment completed.\"}, " +
                "{\"status\":\"STARTED\",\"extensionName\":\"Easy Demo\",\"start\":\"2022-09-10T16:24:47.890+00:00\"" +
                ",\"message\":\"Deployment started.\"}]";
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getEventData()).thenReturn(json);
        EasyEventStatus status = easyEventLogStatusAttributeHandler.get(eventLog);

        assertEquals(EasyEventStatus.IN_PROGRESS, status);
    }

    @Test
    public void testGet_HasErrorAndIncomplete() {
        String json = "[{\"status\":\"SUCCESS\",\"extensionName\":\"Hello World\",\"start\":\"2022-09-10T16:24:47.890+00:00\"," +
                "\"end\":\"2022-09-10T16:24:47.890+00:00\",\"message\":\"Deployment completed.\"}, {\"status\":\"STARTED\"," +
                "\"extensionName\":\"Easy Demo\",\"start\":\"2022-09-10T16:24:47.890+00:00\",\"message\":\"Deployment started.\"}, " +
                "{\"status\":\"ERROR\",\"extensionName\":\"Easy Demo2\", \"start\":\"2022-09-10T16:24:47.890+00:00\"," +
                "\"message\":\"Deployment failed.\"}]";
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getEventData()).thenReturn(json);
        EasyEventStatus status = easyEventLogStatusAttributeHandler.get(eventLog);

        assertEquals(EasyEventStatus.ERROR, status);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testSet() {
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        easyEventLogStatusAttributeHandler.set(eventLog, EasyEventStatus.ERROR);
    }

}