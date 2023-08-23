package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.model.*;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.cluster.PingBroadcastHandler;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.time.FastDateFormat;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyEventStatusAttributeHandlerTest {

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    @InjectMocks
    private DynamicAttributeHandler<EasyEventStatusType, EasyEventModel> easyEventStatusAttributeHandler;

    @Mock
    private ClusterService clusterService;

    @BeforeClass
    public static void setUpGlobal(){
        PingBroadcastHandler handler = mock(PingBroadcastHandler.class);
        MockedStatic<PingBroadcastHandler> broadcastHandlerStaticMock = mockStatic(PingBroadcastHandler.class);
        broadcastHandlerStaticMock.when(PingBroadcastHandler::getInstance).thenReturn(handler);
        PingBroadcastHandler.NodeInfo nodeInfo1 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo2 = mock(PingBroadcastHandler.NodeInfo.class);
        given(handler.getNodes()).willReturn(List.of(nodeInfo1, nodeInfo2));
    }

    @Before
    public void setUp() throws Exception {
        easyEventStatusAttributeHandler = new EasyEventStatusAttributeHandler();
        openMocks(this).close();
    }

    @Test
    public void getAllSuccess() throws Exception {
        given(clusterService.isClusteringEnabled()).willReturn(false);
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel backofficeLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel storefrontLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel backgroundProcessingLocalEvent = mock(EasyLocalEventModel.class);
        given(event.getCode()).willReturn("00000RSE");

        given(event.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        given(extension.getId()).willReturn("helloworld");
        given(extension.getRevision()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "cb4f045"));
        given(extension.getVersion()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2"));
        given(event.getExtension()).willReturn(extension);
        EasyRepositoryModel repository = mock(EasyLocalRepositoryModel.class);
        given(repository.getCode()).willReturn("local-repository");
        given(event.getRepository()).willReturn(repository);
        given(event.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));
        UserModel user = mock(EmployeeModel.class);
        given(user.getUid()).willReturn("anonymous");
        given(event.getUser()).willReturn(user);
        given(event.getLocalEvents()).willReturn(List.of(apiLocalEvent, backofficeLocalEvent, storefrontLocalEvent, backgroundProcessingLocalEvent));
        given(event.getClusterSizeOnEventCreation()).willReturn(4);
        given(event.getMasterNodeId()).willReturn("1");
        given(event.getMasterNodeType()).willReturn("api");

        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs.json");
        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        InputStream backofficeLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/backoffice-logs.json");
        assertNotNull(backofficeLogsStream);
        given(backofficeLocalEvent.getLogs()).willReturn(IOUtils.toString(backofficeLogsStream, StandardCharsets.UTF_8));

        InputStream accstorefrontLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/accstorefront-logs.json");
        assertNotNull(accstorefrontLogsStream);
        given(storefrontLocalEvent.getLogs()).willReturn(IOUtils.toString(accstorefrontLogsStream, StandardCharsets.UTF_8));

        InputStream backgroundProcessingLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/backgroundProcessing-logs.json");
        assertNotNull(backgroundProcessingLogsStream);
        given(backgroundProcessingLocalEvent.getLogs()).willReturn(IOUtils.toString(backgroundProcessingLogsStream, StandardCharsets.UTF_8));

        given(apiLocalEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(backofficeLocalEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(storefrontLocalEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(backgroundProcessingLocalEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.SUCCESS, easyEventStatusAttributeHandler.get(event));

    }

    @Test
    public void getSomeRunning() throws Exception {
        given(clusterService.isClusteringEnabled()).willReturn(false);
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel backofficeLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel storefrontLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel backgroundProcessingLocalEvent = mock(EasyLocalEventModel.class);
        given(event.getCode()).willReturn("00000RSE");
        given(event.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        given(extension.getId()).willReturn("helloworld");
        given(extension.getRevision()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "cb4f045"));
        given(extension.getVersion()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2"));
        given(event.getExtension()).willReturn(extension);
        EasyRepositoryModel repository = mock(EasyLocalRepositoryModel.class);
        given(repository.getCode()).willReturn("local-repository");
        given(event.getRepository()).willReturn(repository);
        given(event.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));
        UserModel user = mock(EmployeeModel.class);
        given(user.getUid()).willReturn("anonymous");
        given(event.getUser()).willReturn(user);
        given(event.getLocalEvents()).willReturn(List.of(apiLocalEvent, backofficeLocalEvent, storefrontLocalEvent, backgroundProcessingLocalEvent));
        given(event.getClusterSizeOnEventCreation()).willReturn(4);
        given(event.getMasterNodeId()).willReturn("1");
        given(event.getMasterNodeType()).willReturn("api");

        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs.json");
        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        given(apiLocalEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(backofficeLocalEvent.getStatus()).willReturn(EasyEventStatusType.RUNNING);
        given(storefrontLocalEvent.getStatus()).willReturn(EasyEventStatusType.RUNNING);
        given(backgroundProcessingLocalEvent.getStatus()).willReturn(EasyEventStatusType.RUNNING);

        assertEquals(EasyEventStatusType.RUNNING, easyEventStatusAttributeHandler.get(event));

    }

    @Test
    public void getMixed() throws Exception {
        given(clusterService.isClusteringEnabled()).willReturn(false);
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel backofficeLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel storefrontLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel backgroundProcessingLocalEvent = mock(EasyLocalEventModel.class);
        given(event.getCode()).willReturn("00000RSE");
        given(event.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        given(extension.getId()).willReturn("helloworld");
        given(extension.getRevision()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "cb4f045"));
        given(extension.getVersion()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2"));
        given(event.getExtension()).willReturn(extension);
        EasyRepositoryModel repository = mock(EasyLocalRepositoryModel.class);
        given(repository.getCode()).willReturn("local-repository");
        given(event.getRepository()).willReturn(repository);
        given(event.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));
        UserModel user = mock(EmployeeModel.class);
        given(user.getUid()).willReturn("anonymous");
        given(event.getUser()).willReturn(user);
        given(event.getLocalEvents()).willReturn(List.of(apiLocalEvent, backofficeLocalEvent, storefrontLocalEvent, backgroundProcessingLocalEvent));
        given(event.getClusterSizeOnEventCreation()).willReturn(4);
        given(event.getMasterNodeId()).willReturn("1");
        given(event.getMasterNodeType()).willReturn("api");

        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs.json");
        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        given(apiLocalEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(backofficeLocalEvent.getStatus()).willReturn(EasyEventStatusType.FAILED);
        given(storefrontLocalEvent.getStatus()).willReturn(EasyEventStatusType.RUNNING);
        given(backgroundProcessingLocalEvent.getStatus()).willReturn(EasyEventStatusType.RUNNING);

        assertEquals(EasyEventStatusType.RUNNING, easyEventStatusAttributeHandler.get(event));

    }

    @Test
    public void getSuccessAndFailed() throws Exception {
        given(clusterService.isClusteringEnabled()).willReturn(false);
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel backofficeLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel storefrontLocalEvent = mock(EasyLocalEventModel.class);
        EasyLocalEventModel backgroundProcessingLocalEvent = mock(EasyLocalEventModel.class);
        given(event.getCode()).willReturn("00000RSE");
        given(event.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        given(extension.getId()).willReturn("helloworld");
        given(extension.getRevision()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "cb4f045"));
        given(extension.getVersion()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2"));
        given(event.getExtension()).willReturn(extension);
        EasyRepositoryModel repository = mock(EasyLocalRepositoryModel.class);
        given(repository.getCode()).willReturn("local-repository");
        given(event.getRepository()).willReturn(repository);
        given(event.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));
        UserModel user = mock(EmployeeModel.class);
        given(user.getUid()).willReturn("anonymous");
        given(event.getUser()).willReturn(user);
        given(event.getLocalEvents()).willReturn(List.of(apiLocalEvent, backofficeLocalEvent, storefrontLocalEvent, backgroundProcessingLocalEvent));
        given(event.getClusterSizeOnEventCreation()).willReturn(4);
        given(event.getMasterNodeId()).willReturn("1");
        given(event.getMasterNodeType()).willReturn("api");

        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs.json");
        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        given(apiLocalEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(backofficeLocalEvent.getStatus()).willReturn(EasyEventStatusType.FAILED);
        given(storefrontLocalEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(backgroundProcessingLocalEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.FAILED, easyEventStatusAttributeHandler.get(event));

    }

    @Test
    public void getMasterFailed() throws Exception {
        given(clusterService.isClusteringEnabled()).willReturn(true);
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(event.getCode()).willReturn("00000RSE");
        given(event.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        given(extension.getId()).willReturn("helloworld");
        given(extension.getRevision()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "cb4f045"));
        given(extension.getVersion()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2"));
        given(event.getExtension()).willReturn(extension);
        EasyRepositoryModel repository = mock(EasyLocalRepositoryModel.class);
        given(repository.getCode()).willReturn("local-repository");
        given(event.getRepository()).willReturn(repository);
        given(event.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));
        UserModel user = mock(EmployeeModel.class);
        given(user.getUid()).willReturn("anonymous");
        given(event.getUser()).willReturn(user);
        given(event.getLocalEvents()).willReturn(List.of(apiLocalEvent));
        given(event.getClusterSizeOnEventCreation()).willReturn(1);
        given(event.getMasterNodeId()).willReturn("1");
        given(event.getMasterNodeType()).willReturn("api");

        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs-with-failed.json");
        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        given(apiLocalEvent.getStatus()).willReturn(EasyEventStatusType.FAILED);

        assertEquals(EasyEventStatusType.FAILED, easyEventStatusAttributeHandler.get(event));

    }

    @Test
    public void getMasterSuccessOtherNotStartedYet() throws Exception {
        given(clusterService.isClusteringEnabled()).willReturn(true);
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(event.getCode()).willReturn("00000RSE");
        given(event.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        given(extension.getId()).willReturn("helloworld");
        given(extension.getRevision()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "cb4f045"));
        given(extension.getVersion()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2"));
        given(event.getExtension()).willReturn(extension);
        EasyRepositoryModel repository = mock(EasyLocalRepositoryModel.class);
        given(repository.getCode()).willReturn("local-repository");
        given(event.getRepository()).willReturn(repository);
        given(event.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));
        UserModel user = mock(EmployeeModel.class);
        given(user.getUid()).willReturn("anonymous");
        given(event.getUser()).willReturn(user);
        given(event.getLocalEvents()).willReturn(List.of(apiLocalEvent));
        given(event.getClusterSizeOnEventCreation()).willReturn(4);
        given(event.getMasterNodeId()).willReturn("1");
        given(event.getMasterNodeType()).willReturn("api");

        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs.json");
        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        given(apiLocalEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.RUNNING, easyEventStatusAttributeHandler.get(event));

    }

    @Test
    public void getMasterRunning() throws Exception {
        given(clusterService.isClusteringEnabled()).willReturn(true);
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(event.getCode()).willReturn("00000RSE");
        given(event.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        given(extension.getId()).willReturn("helloworld");
        given(extension.getRevision()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "cb4f045"));
        given(extension.getVersion()).willReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2"));
        given(event.getExtension()).willReturn(extension);
        EasyRepositoryModel repository = mock(EasyLocalRepositoryModel.class);
        given(repository.getCode()).willReturn("local-repository");
        given(event.getRepository()).willReturn(repository);
        given(event.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));
        UserModel user = mock(EmployeeModel.class);
        given(user.getUid()).willReturn("anonymous");
        given(event.getUser()).willReturn(user);
        given(event.getLocalEvents()).willReturn(List.of(apiLocalEvent));
        given(event.getClusterSizeOnEventCreation()).willReturn(1);
        given(event.getMasterNodeId()).willReturn("1");
        given(event.getMasterNodeType()).willReturn("api");

        given(apiLocalEvent.getCode()).willReturn("00000RSE-1");
        given(apiLocalEvent.getNodeId()).willReturn("1");
        given(apiLocalEvent.getNodeType()).willReturn("api");
        given(apiLocalEvent.getStart()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:47.000+00:00"));

        InputStream apiLogsStream = this.getClass().getResourceAsStream("/easycore/test/eventhandler/eventstatus/api-logs.json");
        assertNotNull(apiLogsStream);
        given(apiLocalEvent.getLogs()).willReturn(IOUtils.toString(apiLogsStream, StandardCharsets.UTF_8));

        given(apiLocalEvent.getStatus()).willReturn(EasyEventStatusType.RUNNING);

        assertEquals(EasyEventStatusType.RUNNING, easyEventStatusAttributeHandler.get(event));

    }
}