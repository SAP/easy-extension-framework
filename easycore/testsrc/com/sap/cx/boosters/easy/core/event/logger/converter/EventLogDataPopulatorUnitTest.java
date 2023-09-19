package com.sap.cx.boosters.easy.core.event.logger.converter;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.model.*;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.time.FastDateFormat;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EventLogDataPopulatorUnitTest {
    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    @InjectMocks
    private Populator<EasyEventModel, EasyEventLogData> eventLogDataPopulator;

    @Mock
    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    @Before
    public void setUp() throws Exception {
        eventLogDataPopulator = new EventLogDataPopulator();
        openMocks(this).close();
    }

    @Test
    public void populate() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        doReturn(4).when(easyEvent).getClusterSizeOnEventCreation();

        EasyLocalEventModel backofficeEvent = mock(EasyLocalEventModel.class);
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:31.000+01:00")).when(backofficeEvent).getStart();
        doReturn(EasyEventStatusType.SUCCESS).when(backofficeEvent).getStatus();
        doReturn("backoffice").when(backofficeEvent).getNodeType();
        doReturn("0").when(backofficeEvent).getNodeId();
        doReturn(easyEvent).when(backofficeEvent).getGlobalEvent();
        doReturn("00000RSE-0").when(backofficeEvent).getCode();
        doReturn(List.of("EXTENSIONCOPY", "LOADPROPERTIES", "LOADMODELCLASSES", "EASYTYPE", "LOADBEANS", "INITSCRIPT", "BACKOFFICECONFIGUPDATE")).when(backofficeEvent).getApplicableTasks();
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:45.000+01:00")).when(backofficeEvent).getEnd();
        doReturn(IOUtils.toString(Objects.requireNonNull(this.getClass().getResourceAsStream(String.format("/easycore/test/eventlogdatapopulator/populate/%s-logs.json", "backoffice"))), StandardCharsets.UTF_8)).when(backofficeEvent).getLogs();
        doReturn(List.of(backofficeEvent)).when(easyLocalEventGenericDao).find(Map.of(EasyLocalEventModel.CODE, "00000RSE-0"));

        EasyLocalEventModel backgroundProcessingEvent = mock(EasyLocalEventModel.class);
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:01.000+01:00")).when(backgroundProcessingEvent).getStart();
        doReturn(EasyEventStatusType.SUCCESS).when(backgroundProcessingEvent).getStatus();
        doReturn("backgroundProcessing").when(backgroundProcessingEvent).getNodeType();
        doReturn("1").when(backgroundProcessingEvent).getNodeId();
        doReturn(easyEvent).when(backgroundProcessingEvent).getGlobalEvent();
        doReturn("00000RSE-1").when(backgroundProcessingEvent).getCode();
        doReturn(List.of("EXTENSIONCOPY", "LOADPROPERTIES", "LOADMODELCLASSES", "EASYTYPE", "LOADBEANS", "IMPEXIMPORT", "INITSCRIPT", "VERSIONUPDATE")).when(backgroundProcessingEvent).getApplicableTasks();
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:31.000+01:00")).when(backgroundProcessingEvent).getEnd();
        doReturn(IOUtils.toString(Objects.requireNonNull(this.getClass().getResourceAsStream(String.format("/easycore/test/eventlogdatapopulator/populate/%s-logs.json", "backgroundProcessing"))), StandardCharsets.UTF_8)).when(backgroundProcessingEvent).getLogs();
        doReturn(List.of(backgroundProcessingEvent)).when(easyLocalEventGenericDao).find(Map.of(EasyLocalEventModel.CODE, "00000RSE-1"));

        EasyLocalEventModel apiEvent = mock(EasyLocalEventModel.class);
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:31.000+01:00")).when(apiEvent).getStart();
        doReturn(EasyEventStatusType.SUCCESS).when(apiEvent).getStatus();
        doReturn("api").when(apiEvent).getNodeType();
        doReturn("2").when(apiEvent).getNodeId();
        doReturn(List.of("EXTENSIONCOPY", "LOADPROPERTIES", "LOADMODELCLASSES", "EASYTYPE", "LOADBEANS", "INITSCRIPT")).when(apiEvent).getApplicableTasks();
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:45.000+01:00")).when(apiEvent).getEnd();
        doReturn(easyEvent).when(apiEvent).getGlobalEvent();
        doReturn("00000RSE-2").when(apiEvent).getCode();
        doReturn(IOUtils.toString(Objects.requireNonNull(this.getClass().getResourceAsStream(String.format("/easycore/test/eventlogdatapopulator/populate/%s-logs.json", "api"))), StandardCharsets.UTF_8)).when(apiEvent).getLogs();
        doReturn(List.of(apiEvent)).when(easyLocalEventGenericDao).find(Map.of(EasyLocalEventModel.CODE, "00000RSE-2"));

        EasyLocalEventModel storefrontEvent = mock(EasyLocalEventModel.class);
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:31.000+01:00")).when(storefrontEvent).getStart();
        doReturn(EasyEventStatusType.SUCCESS).when(storefrontEvent).getStatus();
        doReturn("accstorefront").when(storefrontEvent).getNodeType();
        doReturn("3").when(storefrontEvent).getNodeId();
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:45.000+01:00")).when(storefrontEvent).getEnd();
        doReturn(List.of("EXTENSIONCOPY", "LOADPROPERTIES", "LOADMODELCLASSES", "EASYTYPE", "LOADBEANS", "INITSCRIPT")).when(storefrontEvent).getApplicableTasks();
        doReturn(easyEvent).when(storefrontEvent).getGlobalEvent();
        doReturn("00000RSE-3").when(storefrontEvent).getCode();
        doReturn(IOUtils.toString(Objects.requireNonNull(this.getClass().getResourceAsStream(String.format("/easycore/test/eventlogdatapopulator/populate/%s-logs.json", "accstorefront"))), StandardCharsets.UTF_8)).when(storefrontEvent).getLogs();
        doReturn(List.of(storefrontEvent)).when(easyLocalEventGenericDao).find(Map.of(EasyLocalEventModel.CODE, "00000RSE-3"));

        doReturn(List.of(backofficeEvent, backgroundProcessingEvent, apiEvent, storefrontEvent)).when(easyEvent).getLocalEvents();


        doReturn(EasyEventStatusType.SUCCESS).when(easyEvent).getStatus();
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:46.000+01:00")).when(easyEvent).getEnd();

        EasyEventLogData eventLogData = new EasyEventLogData();

        eventLogDataPopulator.populate(easyEvent, eventLogData);

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.SUCCESS.getCode(), eventLogData.getStatus());
        assertEquals(DATE_FORMAT.parse("2023-09-12T12:00:46.000+01:00"), DATE_FORMAT.parse(eventLogData.getFinishedAt()));
        assertEquals(100, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMaster01() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterOnlyForScenario(easyEvent, "01", EasyEventStatusType.RUNNING, null);

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(0, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMaster02() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterOnlyForScenario(easyEvent, "02", EasyEventStatusType.RUNNING, null);

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(3, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMaster03() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterOnlyForScenario(easyEvent, "03", EasyEventStatusType.RUNNING, null);

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(6, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMaster04() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterOnlyForScenario(easyEvent, "04", EasyEventStatusType.RUNNING, null);

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(9, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMaster05() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterOnlyForScenario(easyEvent, "05", EasyEventStatusType.RUNNING, null);

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(12, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMaster06() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterOnlyForScenario(easyEvent, "06", EasyEventStatusType.RUNNING, null);

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(15, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMaster07() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterOnlyForScenario(easyEvent, "07", EasyEventStatusType.RUNNING, null);

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(18, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMaster08() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterOnlyForScenario(easyEvent, "08", EasyEventStatusType.RUNNING, null);

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(21, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMaster09() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterOnlyForScenario(easyEvent, "09", EasyEventStatusType.RUNNING, "2023-09-12T12:00:45.000+01:00");

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(25, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMaster10() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterOnlyForScenario(easyEvent, "09", EasyEventStatusType.FAILED, "2023-09-12T12:00:45.000+01:00");

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.FAILED.getCode(), eventLogData.getStatus());
        assertEquals(25, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMasterComplete01() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterCompleteScenario(easyEvent, "01", List.of(EasyEventStatusType.SUCCESS, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING), null, List.of("2023-09-12T12:00:45.000+01:00"));

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(25, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMasterComplete02() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterCompleteScenario(easyEvent, "02", List.of(EasyEventStatusType.SUCCESS, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING), null, List.of("2023-09-12T12:00:45.000+01:00"));

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(36, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMasterComplete03() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterCompleteScenario(easyEvent, "03", List.of(EasyEventStatusType.SUCCESS, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING), null, List.of("2023-09-12T12:00:45.000+01:00"));

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(48, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMasterComplete04() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterCompleteScenario(easyEvent, "04", List.of(EasyEventStatusType.SUCCESS, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING), null, List.of("2023-09-12T12:00:45.000+01:00"));

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(60, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMasterComplete05() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterCompleteScenario(easyEvent, "05", List.of(EasyEventStatusType.SUCCESS, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING), null, List.of("2023-09-12T12:00:45.000+01:00"));

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(72, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMasterComplete06() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterCompleteScenario(easyEvent, "06", List.of(EasyEventStatusType.SUCCESS, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING), null, List.of("2023-09-12T12:00:45.000+01:00"));

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(84, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMasterComplete07() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterCompleteScenario(easyEvent, "07", List.of(EasyEventStatusType.SUCCESS, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING), null, List.of("2023-09-12T12:00:45.000+01:00"));

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(96, eventLogData.getProgressPercentage());

    }

    @Test
    public void populateMasterComplete08() throws ParseException, IOException {
        EasyEventModel easyEvent = createBaseEvent();
        EasyEventLogData eventLogData = populateMasterCompleteScenario(easyEvent, "08", List.of(EasyEventStatusType.SUCCESS, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING, EasyEventStatusType.RUNNING), "2023-09-12T12:00:45.000+01:00", List.of("2023-09-12T12:00:45.000+01:00"));

        verifyBaseEvent(eventLogData);

        assertEquals(EasyEventStatusType.RUNNING.getCode(), eventLogData.getStatus());
        assertEquals(100, eventLogData.getProgressPercentage());

    }

    private EasyEventLogData populateMasterCompleteScenario(EasyEventModel easyEvent, String caseNo, List<EasyEventStatusType> localEventsStatuses, String endTime, List<String> localEventsEndTimes) throws ParseException, IOException {
        doReturn(4).when(easyEvent).getClusterSizeOnEventCreation();

        EasyLocalEventModel backgroundProcessingEvent = mock(EasyLocalEventModel.class);
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:01.000+01:00")).when(backgroundProcessingEvent).getStart();
        doReturn(DATE_FORMAT.parse(localEventsEndTimes.get(0))).when(backgroundProcessingEvent).getEnd();
        doReturn(localEventsStatuses.get(0)).when(backgroundProcessingEvent).getStatus();
        doReturn("backgroundProcessing").when(backgroundProcessingEvent).getNodeType();
        doReturn("1").when(backgroundProcessingEvent).getNodeId();
        doReturn(easyEvent).when(backgroundProcessingEvent).getGlobalEvent();
        doReturn("00000RSE-1").when(backgroundProcessingEvent).getCode();
        doReturn(List.of("EXTENSIONCOPY", "LOADPROPERTIES", "LOADMODELCLASSES", "EASYTYPE", "LOADBEANS", "IMPEXIMPORT", "INITSCRIPT", "VERSIONUPDATE")).when(backgroundProcessingEvent).getApplicableTasks();
        doReturn(IOUtils.toString(Objects.requireNonNull(this.getClass().getResourceAsStream(String.format("/easycore/test/eventlogdatapopulator/populate/mastercomplete/%s/%s-logs.json", caseNo, "backgroundProcessing"))), StandardCharsets.UTF_8)).when(backgroundProcessingEvent).getLogs();

        doReturn(List.of(backgroundProcessingEvent)).when(easyLocalEventGenericDao).find(Map.of(EasyLocalEventModel.CODE, "00000RSE-1"));

        EasyLocalEventModel backofficeEvent = mock(EasyLocalEventModel.class);
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:31.000+01:00")).when(backofficeEvent).getStart();
        if (localEventsEndTimes.size() == 4) {
            doReturn(DATE_FORMAT.parse(localEventsEndTimes.get(1))).when(backofficeEvent).getEnd();
        }
        doReturn(localEventsStatuses.get(1)).when(backofficeEvent).getStatus();
        doReturn("backoffice").when(backofficeEvent).getNodeType();
        doReturn("0").when(backofficeEvent).getNodeId();
        doReturn(easyEvent).when(backofficeEvent).getGlobalEvent();
        doReturn("00000RSE-0").when(backofficeEvent).getCode();
        doReturn(List.of("EXTENSIONCOPY", "LOADPROPERTIES", "LOADMODELCLASSES", "EASYTYPE", "LOADBEANS", "INITSCRIPT", "BACKOFFICECONFIGUPDATE")).when(backofficeEvent).getApplicableTasks();
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:45.000+01:00")).when(backofficeEvent).getEnd();
        doReturn(IOUtils.toString(Objects.requireNonNull(this.getClass().getResourceAsStream(String.format("/easycore/test/eventlogdatapopulator/populate/mastercomplete/%s/%s-logs.json", caseNo, "backoffice"))), StandardCharsets.UTF_8)).when(backofficeEvent).getLogs();
        doReturn(List.of(backofficeEvent)).when(easyLocalEventGenericDao).find(Map.of(EasyLocalEventModel.CODE, "00000RSE-0"));

        EasyLocalEventModel apiEvent = mock(EasyLocalEventModel.class);
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:31.000+01:00")).when(apiEvent).getStart();
        if (localEventsEndTimes.size() == 4) {
            doReturn(DATE_FORMAT.parse(localEventsEndTimes.get(2))).when(apiEvent).getEnd();
        }
        doReturn(localEventsStatuses.get(2)).when(apiEvent).getStatus();
        doReturn("api").when(apiEvent).getNodeType();
        doReturn("2").when(apiEvent).getNodeId();
        doReturn(List.of("EXTENSIONCOPY", "LOADPROPERTIES", "LOADMODELCLASSES", "EASYTYPE", "LOADBEANS", "INITSCRIPT")).when(apiEvent).getApplicableTasks();
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:45.000+01:00")).when(apiEvent).getEnd();
        doReturn(easyEvent).when(apiEvent).getGlobalEvent();
        doReturn("00000RSE-2").when(apiEvent).getCode();
        doReturn(IOUtils.toString(Objects.requireNonNull(this.getClass().getResourceAsStream(String.format("/easycore/test/eventlogdatapopulator/populate/mastercomplete/%s/%s-logs.json", caseNo, "api"))), StandardCharsets.UTF_8)).when(apiEvent).getLogs();
        doReturn(List.of(apiEvent)).when(easyLocalEventGenericDao).find(Map.of(EasyLocalEventModel.CODE, "00000RSE-2"));

        EasyLocalEventModel storefrontEvent = mock(EasyLocalEventModel.class);
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:31.000+01:00")).when(storefrontEvent).getStart();
        if (localEventsEndTimes.size() == 4) {
            doReturn(DATE_FORMAT.parse(localEventsEndTimes.get(3))).when(storefrontEvent).getEnd();
        }
        doReturn(localEventsStatuses.get(3)).when(storefrontEvent).getStatus();
        doReturn("accstorefront").when(storefrontEvent).getNodeType();
        doReturn("3").when(storefrontEvent).getNodeId();
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:45.000+01:00")).when(storefrontEvent).getEnd();
        doReturn(List.of("EXTENSIONCOPY", "LOADPROPERTIES", "LOADMODELCLASSES", "EASYTYPE", "LOADBEANS", "INITSCRIPT")).when(storefrontEvent).getApplicableTasks();
        doReturn(easyEvent).when(storefrontEvent).getGlobalEvent();
        doReturn("00000RSE-3").when(storefrontEvent).getCode();
        doReturn(IOUtils.toString(Objects.requireNonNull(this.getClass().getResourceAsStream(String.format("/easycore/test/eventlogdatapopulator/populate/mastercomplete/%s/%s-logs.json", caseNo, "accstorefront"))), StandardCharsets.UTF_8)).when(storefrontEvent).getLogs();
        doReturn(List.of(storefrontEvent)).when(easyLocalEventGenericDao).find(Map.of(EasyLocalEventModel.CODE, "00000RSE-3"));

        doReturn(List.of(backgroundProcessingEvent, backofficeEvent, apiEvent, storefrontEvent)).when(easyEvent).getLocalEvents();

        doReturn(EasyEventStatusType.RUNNING).when(easyEvent).getStatus();
        if (null != endTime) {
            doReturn(DATE_FORMAT.parse(endTime)).when(easyEvent).getEnd();
        }

        EasyEventLogData eventLogData = new EasyEventLogData();

        eventLogDataPopulator.populate(easyEvent, eventLogData);
        return eventLogData;
    }

    private EasyEventLogData populateMasterOnlyForScenario(EasyEventModel easyEvent, String caseNo, EasyEventStatusType localEventsStatus, String endTime) throws ParseException, IOException {

        doReturn(4).when(easyEvent).getClusterSizeOnEventCreation();

        EasyLocalEventModel backgroundProcessingEvent = mock(EasyLocalEventModel.class);
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:01.000+01:00")).when(backgroundProcessingEvent).getStart();
        if (null != endTime) {
            doReturn(DATE_FORMAT.parse(endTime)).when(backgroundProcessingEvent).getEnd();
        }
        doReturn(localEventsStatus).when(backgroundProcessingEvent).getStatus();
        doReturn("backgroundProcessing").when(backgroundProcessingEvent).getNodeType();
        doReturn("1").when(backgroundProcessingEvent).getNodeId();
        doReturn(easyEvent).when(backgroundProcessingEvent).getGlobalEvent();
        doReturn("00000RSE-1").when(backgroundProcessingEvent).getCode();
        doReturn(List.of("EXTENSIONCOPY", "LOADPROPERTIES", "LOADMODELCLASSES", "EASYTYPE", "LOADBEANS", "IMPEXIMPORT", "INITSCRIPT", "VERSIONUPDATE")).when(backgroundProcessingEvent).getApplicableTasks();
        doReturn(IOUtils.toString(Objects.requireNonNull(this.getClass().getResourceAsStream(String.format("/easycore/test/eventlogdatapopulator/populate/master/%s/%s-logs.json", caseNo, "backgroundProcessing"))), StandardCharsets.UTF_8)).when(backgroundProcessingEvent).getLogs();
        doReturn(List.of(backgroundProcessingEvent)).when(easyLocalEventGenericDao).find(Map.of(EasyLocalEventModel.CODE, "00000RSE-1"));

        doReturn(List.of(backgroundProcessingEvent)).when(easyEvent).getLocalEvents();

        if (localEventsStatus == EasyEventStatusType.FAILED) {
            doReturn(EasyEventStatusType.FAILED).when(easyEvent).getStatus();
        } else {
            doReturn(EasyEventStatusType.RUNNING).when(easyEvent).getStatus();
        }

        EasyEventLogData eventLogData = new EasyEventLogData();

        eventLogDataPopulator.populate(easyEvent, eventLogData);
        return eventLogData;
    }

    private void verifyBaseEvent(EasyEventLogData eventLogData) throws ParseException {
        assertEquals("00000RSE", eventLogData.getEventId());
        assertEquals(EasyEventTypeEnum.INSTALL_EXTENSION.getCode(), eventLogData.getType());
        assertEquals("1", eventLogData.getMasterNodeId());
        assertEquals("backgroundProcessing", eventLogData.getMasterNodeType());
        assertEquals("test", eventLogData.getExtensionId());
        assertEquals("sample", eventLogData.getRepository());
        assertEquals("admin", eventLogData.getUserId());
        assertEquals(DATE_FORMAT.parse("2023-09-12T12:00:00.000+01:00"), DATE_FORMAT.parse(eventLogData.getStartedAt()));
        assertEquals("h87bu8", eventLogData.getRepositoryRevision());
        assertEquals("0.0.1", eventLogData.getExtensionVersion());

    }

    private static EasyEventModel createBaseEvent() throws ParseException {
        EasyEventModel easyEvent = mock(EasyEventModel.class);
        doReturn("00000RSE").when(easyEvent).getCode();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(easyEvent).getType();
        doReturn("1").when(easyEvent).getMasterNodeId();
        doReturn("backgroundProcessing").when(easyEvent).getMasterNodeType();
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn("test").when(extension).getId();
        doReturn(extension).when(easyEvent).getExtension();
        EasyRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(repository).when(easyEvent).getRepository();
        doReturn("sample").when(repository).getCode();
        UserModel user = mock(EmployeeModel.class);
        doReturn("admin").when(user).getUid();
        doReturn(user).when(easyEvent).getUser();
        doReturn("h87bu8").when(easyEvent).getRepositoryRevision();
        doReturn("0.0.1").when(easyEvent).getExtensionVersion();
        doReturn(DATE_FORMAT.parse("2023-09-12T12:00:00.000+01:00")).when(easyEvent).getStart();
        return easyEvent;
    }

}