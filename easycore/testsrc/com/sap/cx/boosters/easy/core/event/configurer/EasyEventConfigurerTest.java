package com.sap.cx.boosters.easy.core.event.configurer;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.configurer.impl.DefaultEasyEventConfigurer;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.cluster.PingBroadcastHandler;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.user.UserService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyEventConfigurerTest {

    @InjectMocks
    private EasyEventConfigurer easyEventConfigurer;

    @Mock
    private ClusterService clusterService;

    @Mock
    private UserService userService;

    @Mock
    private KeyGenerator easyEventIdGenerator;

    @Mock
    private EasyRepositoryModel repository;

    @Mock
    private EasyExtensionModel extension;

    @Mock
    private EmployeeModel user;

    @Before
    public void setUp() throws Exception {
        easyEventConfigurer = new DefaultEasyEventConfigurer();
        ((DefaultEasyEventConfigurer) easyEventConfigurer).setMasterNodeGroup("backgroundProcessing");
        openMocks(this).close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void configureForUpdateRepository_NullEvent() {
        easyEventConfigurer.configure(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void configure_EventWithoutEventType() {
        EasyEventModel event = mock(EasyEventModel.class);
        easyEventConfigurer.configure(event);
    }

    @Test(expected = IllegalArgumentException.class)
    public void configure_EventWithoutRepository() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(event).getType();

        easyEventConfigurer.configure(event);
    }

    @Test
    public void configureForUpdateRepository_Local() {
        EasyEventModel event = mock(EasyEventModel.class);

        doReturn(repository).when(event).getRepository();
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(event).getType();

        doReturn(user).when(userService).getCurrentUser();
        doReturn(false).when(clusterService).isClusteringEnabled();
        doReturn("0000001").when(easyEventIdGenerator).generate();

        easyEventConfigurer.configure(event);

        verify(event, atMostOnce()).setCode("0000001");
        verify(event, atMostOnce()).setMasterNodeId("0");
        verify(event, atMostOnce()).setMasterNodeType(EasyCoreConstants.LOCAL);
        verify(event, atMostOnce()).setStart(any(Date.class));
        verify(event, atMostOnce()).setUser(user);

    }

    @Test
    public void configureForUpdateRepository_ClusterSize4() {
        EasyEventModel event = mock(EasyEventModel.class);

        doReturn(repository).when(event).getRepository();
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(event).getType();

        doReturn(user).when(userService).getCurrentUser();
        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(3).when(clusterService).getClusterId();

        doReturn("0000001").when(easyEventIdGenerator).generate();

        PingBroadcastHandler handler = mock(PingBroadcastHandler.class);
        try (MockedStatic<PingBroadcastHandler> broadcastHandlerStaticMock = mockStatic(PingBroadcastHandler.class)) {
            broadcastHandlerStaticMock.when(PingBroadcastHandler::getInstance).thenReturn(handler);
        }
        PingBroadcastHandler.NodeInfo nodeInfo1 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo2 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo3 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo4 = mock(PingBroadcastHandler.NodeInfo.class);
        doReturn(List.of(nodeInfo1, nodeInfo2, nodeInfo3, nodeInfo4)).when(handler).getNodes();

        easyEventConfigurer.configure(event);

        verify(event, atMostOnce()).setCode("0000001");
        verify(event, atMostOnce()).setMasterNodeId("3");
        verify(event, atMostOnce()).setMasterNodeType("backgroundProcessing");
        verify(event, atMostOnce()).setStart(any(Date.class));
        verify(event, atMostOnce()).setUser(user);
        verify(event, atMostOnce()).setClusterSizeOnEventCreation(4);

    }

    @Test
    public void configureForInstallExtension_Local() {
        EasyEventModel event = mock(EasyEventModel.class);

        doReturn(repository).when(event).getRepository();
        doReturn(extension).when(event).getExtension();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();

        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "h8h8h88")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2")).when(extension).getRevision();

        doReturn(user).when(userService).getCurrentUser();
        doReturn(false).when(clusterService).isClusteringEnabled();
        doReturn("0000001").when(easyEventIdGenerator).generate();

        easyEventConfigurer.configure(event);

        verify(event, atMostOnce()).setCode("0000001");
        verify(event, atMostOnce()).setMasterNodeId("0");
        verify(event, atMostOnce()).setMasterNodeType(EasyCoreConstants.LOCAL);
        verify(event, atMostOnce()).setStart(any(Date.class));
        verify(event, atMostOnce()).setUser(user);
        verify(event, atMostOnce()).setRepositoryRevision("h8h8h88");
        verify(event, atMostOnce()).setExtensionVersion("0.0.2");

    }

    @Test
    public void configureForInstallExtension_ClusterSize4() {
        EasyEventModel event = mock(EasyEventModel.class);

        doReturn(repository).when(event).getRepository();
        doReturn(extension).when(event).getExtension();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();

        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "h8h8h88")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2")).when(extension).getRevision();

        doReturn(user).when(userService).getCurrentUser();
        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(3).when(clusterService).getClusterId();

        doReturn("0000001").when(easyEventIdGenerator).generate();

        PingBroadcastHandler handler = mock(PingBroadcastHandler.class);
        try (MockedStatic<PingBroadcastHandler> broadcastHandlerStaticMock = mockStatic(PingBroadcastHandler.class)) {
            broadcastHandlerStaticMock.when(PingBroadcastHandler::getInstance).thenReturn(handler);
        }
        PingBroadcastHandler.NodeInfo nodeInfo1 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo2 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo3 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo4 = mock(PingBroadcastHandler.NodeInfo.class);
        doReturn(List.of(nodeInfo1, nodeInfo2, nodeInfo3, nodeInfo4)).when(handler).getNodes();

        easyEventConfigurer.configure(event);

        verify(event, atMostOnce()).setCode("0000001");
        verify(event, atMostOnce()).setMasterNodeId("3");
        verify(event, atMostOnce()).setMasterNodeType("backgroundProcessing");
        verify(event, atMostOnce()).setStart(any(Date.class));
        verify(event, atMostOnce()).setUser(user);
        verify(event, atMostOnce()).setClusterSizeOnEventCreation(4);
        verify(event, atMostOnce()).setRepositoryRevision("h8h8h88");
        verify(event, atMostOnce()).setExtensionVersion("0.0.2");
    }

    @Test
    public void configureForReInstallExtension_Local() {
        EasyEventModel event = mock(EasyEventModel.class);

        doReturn(repository).when(event).getRepository();
        doReturn(extension).when(event).getExtension();
        doReturn(EasyEventTypeEnum.REINSTALL_EXTENSION).when(event).getType();

        doReturn(Map.of(ExtensionVersionType.INSTALLED, "h8h8h88")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "h8h8h89")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "0.0.2")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2")).when(extension).getRevision();

        doReturn(user).when(userService).getCurrentUser();
        doReturn(false).when(clusterService).isClusteringEnabled();
        doReturn("0000001").when(easyEventIdGenerator).generate();

        easyEventConfigurer.configure(event);

        verify(event, atMostOnce()).setCode("0000001");
        verify(event, atMostOnce()).setMasterNodeId("0");
        verify(event, atMostOnce()).setMasterNodeType(EasyCoreConstants.LOCAL);
        verify(event, atMostOnce()).setStart(any(Date.class));
        verify(event, atMostOnce()).setUser(user);
        verify(event, atMostOnce()).setRepositoryRevision("h8h8h88");
        verify(event, atMostOnce()).setExtensionVersion("0.0.2");

    }

    @Test
    public void configureForReInstallExtension_ClusterSize4() {
        EasyEventModel event = mock(EasyEventModel.class);

        doReturn(repository).when(event).getRepository();
        doReturn(extension).when(event).getExtension();
        doReturn(EasyEventTypeEnum.REINSTALL_EXTENSION).when(event).getType();

        doReturn(Map.of(ExtensionVersionType.INSTALLED, "h8h8h88")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "h8h8h89")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "0.0.2")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2")).when(extension).getRevision();

        doReturn(user).when(userService).getCurrentUser();
        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(3).when(clusterService).getClusterId();

        doReturn("0000001").when(easyEventIdGenerator).generate();

        PingBroadcastHandler handler = mock(PingBroadcastHandler.class);
        try (MockedStatic<PingBroadcastHandler> broadcastHandlerStaticMock = mockStatic(PingBroadcastHandler.class)) {
            broadcastHandlerStaticMock.when(PingBroadcastHandler::getInstance).thenReturn(handler);
        }
        PingBroadcastHandler.NodeInfo nodeInfo1 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo2 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo3 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo4 = mock(PingBroadcastHandler.NodeInfo.class);
        doReturn(List.of(nodeInfo1, nodeInfo2, nodeInfo3, nodeInfo4)).when(handler).getNodes();

        easyEventConfigurer.configure(event);

        verify(event, atMostOnce()).setCode("0000001");
        verify(event, atMostOnce()).setMasterNodeId("3");
        verify(event, atMostOnce()).setMasterNodeType("backgroundProcessing");
        verify(event, atMostOnce()).setStart(any(Date.class));
        verify(event, atMostOnce()).setUser(user);
        verify(event, atMostOnce()).setClusterSizeOnEventCreation(4);
        verify(event, atMostOnce()).setRepositoryRevision("h8h8h88");
        verify(event, atMostOnce()).setExtensionVersion("0.0.2");
    }

    @Test
    public void configureForUnInstallExtension_Local() {
        EasyEventModel event = mock(EasyEventModel.class);

        doReturn(repository).when(event).getRepository();
        doReturn(extension).when(event).getExtension();
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();

        doReturn(Map.of(ExtensionVersionType.INSTALLED, "h8h8h88")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "h8h8h89")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "0.0.2")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2")).when(extension).getRevision();

        doReturn(user).when(userService).getCurrentUser();
        doReturn(false).when(clusterService).isClusteringEnabled();
        doReturn("0000001").when(easyEventIdGenerator).generate();

        easyEventConfigurer.configure(event);

        verify(event, atMostOnce()).setCode("0000001");
        verify(event, atMostOnce()).setMasterNodeId("0");
        verify(event, atMostOnce()).setMasterNodeType(EasyCoreConstants.LOCAL);
        verify(event, atMostOnce()).setStart(any(Date.class));
        verify(event, atMostOnce()).setUser(user);
        verify(event, atMostOnce()).setRepositoryRevision("h8h8h89");
        verify(event, atMostOnce()).setExtensionVersion("0.0.2");

    }

    @Test
    public void configureForUnInstallExtension_ClusterSize4() {
        EasyEventModel event = mock(EasyEventModel.class);

        doReturn(repository).when(event).getRepository();
        doReturn(extension).when(event).getExtension();
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();

        doReturn(Map.of(ExtensionVersionType.INSTALLED, "h8h8h88")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "h8h8h89")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "0.0.2")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2")).when(extension).getRevision();

        doReturn(user).when(userService).getCurrentUser();
        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(3).when(clusterService).getClusterId();

        doReturn("0000001").when(easyEventIdGenerator).generate();

        PingBroadcastHandler handler = mock(PingBroadcastHandler.class);
        try (MockedStatic<PingBroadcastHandler> broadcastHandlerStaticMock = mockStatic(PingBroadcastHandler.class)) {
            broadcastHandlerStaticMock.when(PingBroadcastHandler::getInstance).thenReturn(handler);
        }
        PingBroadcastHandler.NodeInfo nodeInfo1 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo2 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo3 = mock(PingBroadcastHandler.NodeInfo.class);
        PingBroadcastHandler.NodeInfo nodeInfo4 = mock(PingBroadcastHandler.NodeInfo.class);
        doReturn(List.of(nodeInfo1, nodeInfo2, nodeInfo3, nodeInfo4)).when(handler).getNodes();

        easyEventConfigurer.configure(event);

        verify(event, atMostOnce()).setCode("0000001");
        verify(event, atMostOnce()).setMasterNodeId("3");
        verify(event, atMostOnce()).setMasterNodeType("backgroundProcessing");
        verify(event, atMostOnce()).setStart(any(Date.class));
        verify(event, atMostOnce()).setUser(user);
        verify(event, atMostOnce()).setClusterSizeOnEventCreation(4);
        verify(event, atMostOnce()).setRepositoryRevision("h8h8h89");
        verify(event, atMostOnce()).setExtensionVersion("0.0.2");
    }
}
