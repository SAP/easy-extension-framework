package com.sap.cx.boosters.easy.core.startup;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventSender;
import de.hybris.platform.servicelayer.tenant.TenantService;
import org.apache.catalina.LifecycleState;
import org.apache.catalina.Server;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import javax.management.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyStartupLoaderTest {

    @InjectMocks
    private EasyStartupLoader loader;

    @Mock
    private EasyStartupLoadingStatusHolder easyStartupLoadingStatusHolder;

    @Mock
    private EventSender eventSender;

    @Mock
    private TenantService tenantService;

    @Mock
    private ClusterService clusterService;

    @Mock
    private MBeanServer mBeanServer;

    @Before
    public void setUp() throws Exception {
        loader = new EasyStartupLoader();
        openMocks(this).close();
    }

    @Test
    public void loadAlreadyExecuted() throws ReflectionException, MalformedObjectNameException, AttributeNotFoundException, InstanceNotFoundException, MBeanException {
        doReturn(true).when(easyStartupLoadingStatusHolder).isEasyStartupLoadExecuted();
        try (MockedStatic<MBeanServerFactory> mockedMBeanServerFactory = mockStatic(MBeanServerFactory.class)) {
            loader.load();
            mockedMBeanServerFactory.verifyNoInteractions();
        }
    }

    @Test
    public void loadNoCatalinaServerFound() throws ReflectionException, MalformedObjectNameException, AttributeNotFoundException, InstanceNotFoundException, MBeanException {
        doReturn(false).when(easyStartupLoadingStatusHolder).isEasyStartupLoadExecuted();
        doReturn(Collections.emptySet()).when(mBeanServer).queryNames(any(), any());
        try (MockedStatic<MBeanServerFactory> mockedMBeanServerFactory = mockStatic(MBeanServerFactory.class)) {
            List<MBeanServer> mBeanServers = new ArrayList<>();
            mBeanServers.add(mBeanServer);
            mockedMBeanServerFactory.when(() -> MBeanServerFactory.findMBeanServer(null)).thenReturn(mBeanServers);
            loader.load();
            verify(mBeanServer, never()).getAttribute(any(), any());
        }
    }

    @Test
    public void loadCatalinaServerNotStarted() throws ReflectionException, MalformedObjectNameException, AttributeNotFoundException, InstanceNotFoundException, MBeanException {
        doReturn(false).when(easyStartupLoadingStatusHolder).isEasyStartupLoadExecuted();
        ObjectName name = mock(ObjectName.class);
        doReturn(Set.of(name)).when(mBeanServer).queryNames(any(), any());
        Server server = mock(Server.class);
        doReturn(server).when(mBeanServer).getAttribute(any(), any());
        doReturn(LifecycleState.STARTING).when(server).getState();
        try (MockedStatic<MBeanServerFactory> mockedMBeanServerFactory = mockStatic(MBeanServerFactory.class)) {
            List<MBeanServer> mBeanServers = new ArrayList<>();
            mBeanServers.add(mBeanServer);
            mockedMBeanServerFactory.when(() -> MBeanServerFactory.findMBeanServer(null)).thenReturn(mBeanServers);
            loader.load();
            verify(easyStartupLoadingStatusHolder, never()).setEasyStartupLoadExecuted(true);
        }
    }

    @Test
    public void load() throws ReflectionException, MalformedObjectNameException, AttributeNotFoundException, InstanceNotFoundException, MBeanException {
        doReturn(false).when(easyStartupLoadingStatusHolder).isEasyStartupLoadExecuted();
        ObjectName name = mock(ObjectName.class);
        doReturn(Set.of(name)).when(mBeanServer).queryNames(any(), any());
        Server server = mock(Server.class);
        doReturn(server).when(mBeanServer).getAttribute(any(), any());
        doReturn(LifecycleState.STARTED).when(server).getState();

        JaloSession session = mock(JaloSession.class);
        doNothing().when(session).activate();
        try (MockedStatic<JaloSession> mockedJaloSession = mockStatic(JaloSession.class)) {
            mockedJaloSession.when(JaloSession::getCurrentSession).thenReturn(session);
        }

        doReturn("junit").when(tenantService).getCurrentTenantId();
        doReturn(0).when(clusterService).getClusterId();
        doReturn(894787568L).when(clusterService).getClusterIslandId();
        doNothing().when(eventSender).sendEvent(any());

        try (MockedStatic<MBeanServerFactory> mockedMBeanServerFactory = mockStatic(MBeanServerFactory.class)) {
            List<MBeanServer> mBeanServers = new ArrayList<>();
            mBeanServers.add(mBeanServer);
            mockedMBeanServerFactory.when(() -> MBeanServerFactory.findMBeanServer(null)).thenReturn(mBeanServers);
            loader.load();
            verify(eventSender, atMostOnce()).sendEvent(any());
        }
    }
}