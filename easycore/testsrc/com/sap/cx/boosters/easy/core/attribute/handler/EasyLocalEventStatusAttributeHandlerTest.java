package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.time.FastDateFormat;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.MockitoAnnotations.openMocks;

public class EasyLocalEventStatusAttributeHandlerTest {

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    @InjectMocks
    private DynamicAttributeHandler<EasyEventStatusType, EasyLocalEventModel> easyLocalEventStatusAttributeHandler;

    @Before
    public void setUp() throws Exception {
        easyLocalEventStatusAttributeHandler = new EasyLocalEventStatusAttributeHandler();
        openMocks(this).close();
    }

    @Test
    public void get() throws Exception {
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs.json");

        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        assertEquals(EasyEventStatusType.SUCCESS, easyLocalEventStatusAttributeHandler.get(apiLocalEvent));
    }

    @Test
    public void get_NoLogs() throws Exception {
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        assertEquals(EasyEventStatusType.RUNNING, easyLocalEventStatusAttributeHandler.get(apiLocalEvent));
    }

    @Test
    public void get_NoLogsWithRunningTasks() throws Exception {
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs-running.json");

        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        assertEquals(EasyEventStatusType.RUNNING, easyLocalEventStatusAttributeHandler.get(apiLocalEvent));
    }

    @Test
    public void get_NoLogsWithMixedTasksStatuses() throws Exception {
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs-mixed.json");

        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        assertEquals(EasyEventStatusType.RUNNING, easyLocalEventStatusAttributeHandler.get(apiLocalEvent));
    }

    @Test
    public void get_NoLogsWithSuccessAndFailedTasksStatuses() throws Exception {
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs-with-failed.json");

        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        assertEquals(EasyEventStatusType.FAILED, easyLocalEventStatusAttributeHandler.get(apiLocalEvent));
    }

    @Test
    public void get_Generic_Failed() throws Exception {
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs-generic-failed.json");

        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        assertEquals(EasyEventStatusType.FAILED, easyLocalEventStatusAttributeHandler.get(apiLocalEvent));
    }
}