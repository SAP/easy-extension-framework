package com.sap.cx.boosters.easy.core.startup;

import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventSender;
import de.hybris.platform.servicelayer.tenant.TenantService;
import org.apache.catalina.Lifecycle;
import org.apache.catalina.LifecycleEvent;
import org.apache.catalina.LifecycleListener;
import org.apache.catalina.LifecycleState;
import org.apache.catalina.Server;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import javax.management.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@UnitTest
class EasyStartupLoaderTest {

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
    @Mock
    private Lifecycle engine;
    @Mock
    private EasyExtensionService easyExtensionService;
    @Mock
    private Runnable stayOutOfService;

    @BeforeEach
    void setUp() throws Exception {
        loader = new EasyStartupLoader();
        loader.setActivateMasterTenant(false);
        MockitoAnnotations.openMocks(this).close();
    }

    @Test
    void load_alreadyExecuted_doesNotQueryMBeanServer() throws Exception {
        when(easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()).thenReturn(true);

        try (MockedStatic<MBeanServerFactory> mocked = mockStatic(MBeanServerFactory.class)) {
            loader.load();
            mocked.verifyNoInteractions();
        }
    }

    @Test
    void load_noMBeanServerFound_skipsReload() throws Exception {
        when(easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()).thenReturn(false);

        try (MockedStatic<MBeanServerFactory> mocked = mockStatic(MBeanServerFactory.class)) {
            mocked.when(() -> MBeanServerFactory.findMBeanServer(null)).thenReturn(new ArrayList<>());
            loader.load();
            verify(mBeanServer, never()).queryNames(any(), any());
        }
    }

    @Test
    void load_catalinaServerMBeanNotFound_skipsReload() throws Exception {
        when(easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()).thenReturn(false);
        when(mBeanServer.queryNames(any(), any())).thenReturn(Set.of());

        try (MockedStatic<MBeanServerFactory> mocked = mockStatic(MBeanServerFactory.class)) {
            mocked.when(() -> MBeanServerFactory.findMBeanServer(null)).thenReturn(new ArrayList<>(List.of(mBeanServer)));
            loader.load();
            verify(mBeanServer, never()).getAttribute(any(), any());
        }
    }

    @ParameterizedTest(name = "server in state {0} does not trigger reload")
    @EnumSource(value = LifecycleState.class, names = {"STARTING", "INITIALIZED", "STOPPED", "STOPPING"})
    void load_serverNotStarted_doesNotTriggerReload(LifecycleState state) throws Exception {
        when(easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()).thenReturn(false);
        ObjectName name = mock(ObjectName.class);
        when(mBeanServer.queryNames(any(), any())).thenReturn(Set.of(name));
        Server server = mock(Server.class);
        when(mBeanServer.getAttribute(any(), any())).thenReturn(server);
        when(server.getState()).thenReturn(state);

        try (MockedStatic<MBeanServerFactory> mocked = mockStatic(MBeanServerFactory.class)) {
            mocked.when(() -> MBeanServerFactory.findMBeanServer(null)).thenReturn(new ArrayList<>(List.of(mBeanServer)));
            loader.load();
            verify(easyStartupLoadingStatusHolder, never()).setEasyStartupLoadExecuted(true);
            verify(eventSender, never()).sendEvent(any());
        }
    }

    @Test
    void load_serverStarted_marksExecutedAndPublishesEvent() throws Exception {
        when(easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()).thenReturn(false);
        ObjectName name = mock(ObjectName.class);
        when(mBeanServer.queryNames(any(), any())).thenReturn(Set.of(name));
        Server server = mock(Server.class);
        when(mBeanServer.getAttribute(any(), any())).thenReturn(server);
        when(server.getState()).thenReturn(LifecycleState.STARTED);
        when(tenantService.getCurrentTenantId()).thenReturn("junit");
        when(clusterService.getClusterId()).thenReturn(0);
        when(clusterService.getClusterIslandId()).thenReturn(1L);

        try (MockedStatic<MBeanServerFactory> mocked = mockStatic(MBeanServerFactory.class)) {
            mocked.when(() -> MBeanServerFactory.findMBeanServer(null)).thenReturn(new ArrayList<>(List.of(mBeanServer)));
            loader.load();
            verify(easyStartupLoadingStatusHolder).setEasyStartupLoadExecuted(true);
            verify(eventSender).sendEvent(any());
        }
    }

    // ── loading before the first request ──────────────────────────────────

    @Test
    void loadBeforeRequests_loadsWhenAllWebApplicationsAreStarted_andWaits() throws Exception {
        final LifecycleListener listener = this.registerListener(LifecycleState.STARTING_PREP);

        listener.lifecycleEvent(new LifecycleEvent(engine, Lifecycle.START_EVENT, null));
        verify(eventSender, never()).sendEvent(any());

        listener.lifecycleEvent(new LifecycleEvent(engine, Lifecycle.AFTER_START_EVENT, null));
        final InOrder order = inOrder(easyStartupLoadingStatusHolder, eventSender);
        order.verify(easyStartupLoadingStatusHolder).setEasyStartupLoadExecuted(true);
        order.verify(eventSender).sendEvent(any());
        order.verify(easyStartupLoadingStatusHolder).awaitEasyStartupLoadFinished(60);
    }

    @Test
    void loadBeforeRequests_failure_doesNotStopTheServer() {
        final LifecycleListener listener = this.registerListener(LifecycleState.STARTING_PREP);
        doThrow(new IllegalStateException("no database")).when(eventSender).sendEvent(any());

        assertDoesNotThrow(() -> listener.lifecycleEvent(new LifecycleEvent(engine, Lifecycle.AFTER_START_EVENT, null)));
    }

    @Test
    void loadBeforeRequests_alreadyLoaded_doesNotLoadAgain() {
        final LifecycleListener listener = this.registerListener(LifecycleState.STARTING_PREP);
        when(easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()).thenReturn(true);

        listener.lifecycleEvent(new LifecycleEvent(engine, Lifecycle.AFTER_START_EVENT, null));

        verify(eventSender, never()).sendEvent(any());
    }

    @Test
    void loadBeforeRequests_serverAlreadyRunning_leavesItToTheSchedule() {
        assertNull(this.registerListener(LifecycleState.STARTED));
    }

    @Test
    void loadBeforeRequests_switchedOff_doesNothing() {
        loader.setLoadTimeoutSeconds(0);

        try (MockedStatic<MBeanServerFactory> mocked = mockStatic(MBeanServerFactory.class)) {
            loader.loadBeforeRequests();
            mocked.verifyNoInteractions();
        }
    }

    // ── required extensions ───────────────────────────────────────────────

    static Stream<Arguments> requiredCases() {
        return Stream.of(
                arguments("required, loaded", true, true, true, false),
                arguments("required, not loaded", true, false, true, true),
                arguments("required, not loaded, but switched off", true, false, false, false),
                arguments("not required, not loaded", false, false, true, false),
                arguments("older definition without the attribute", null, false, true, false)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("requiredCases")
    void required(final String description, final Boolean required, final boolean loaded, final boolean enabled, final boolean outOfService) throws Exception {
        this.installedExtension(required, loaded);
        when(easyStartupLoadingStatusHolder.awaitEasyStartupLoadFinished(60)).thenReturn(true);
        loader.setRequiredEnabled(enabled);

        this.startEngine();

        verify(stayOutOfService, times(outOfService ? 1 : 0)).run();
    }

    @Test
    void required_timeLimitReached_staysOutOfService() throws Exception {
        this.installedExtension(true, false);
        when(easyStartupLoadingStatusHolder.awaitEasyStartupLoadFinished(60)).thenReturn(false);

        this.startEngine();

        verify(stayOutOfService).run();
    }

    @Test
    void required_loadingCouldNotBeStarted_staysOutOfService() {
        this.installedExtension(true, false);
        doThrow(new IllegalStateException("no event service")).when(eventSender).sendEvent(any());

        this.startEngine();

        verify(stayOutOfService).run();
    }

    @Test
    void required_systemNotInitialized_startsTheServer() {
        when(easyExtensionService.getInstalledExtensions()).thenThrow(new IllegalStateException("no tables"));

        this.startEngine();

        verify(stayOutOfService, never()).run();
    }

    @ParameterizedTest(name = "server found: {0}")
    @ValueSource(booleans = {true, false})
    void isInServer_looksForTheServer(final boolean found) throws Exception {
        when(mBeanServer.queryNames(any(), any())).thenReturn(found ? Set.of(mock(ObjectName.class)) : Set.of());

        try (MockedStatic<MBeanServerFactory> mocked = mockStatic(MBeanServerFactory.class)) {
            mocked.when(() -> MBeanServerFactory.findMBeanServer(null)).thenReturn(new ArrayList<>(List.of(mBeanServer)));
            assertEquals(found, loader.isInServer());
        }
    }

    @Test
    void isInServer_noMBeanServer() {
        try (MockedStatic<MBeanServerFactory> mocked = mockStatic(MBeanServerFactory.class)) {
            mocked.when(() -> MBeanServerFactory.findMBeanServer(null)).thenReturn(new ArrayList<>());
            assertFalse(loader.isInServer());
        }
    }

    private void installedExtension(final Boolean required, final boolean loaded) {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getId()).thenReturn("refunds");
        when(extension.getRequiredForStartup()).thenReturn(required);
        when(easyExtensionService.getInstalledExtensions()).thenReturn(List.of(extension));
        when(easyStartupLoadingStatusHolder.isExtensionLoaded(extension)).thenReturn(loaded);
    }

    private void startEngine() {
        this.registerListener(LifecycleState.STARTING_PREP).lifecycleEvent(new LifecycleEvent(engine, Lifecycle.AFTER_START_EVENT, null));
    }

    private LifecycleListener registerListener(final LifecycleState engineState) {
        loader.setLoadTimeoutSeconds(60);
        when(engine.getState()).thenReturn(engineState);
        loader.loadAfterStartOf(engine, stayOutOfService);
        final ArgumentCaptor<LifecycleListener> captor = ArgumentCaptor.forClass(LifecycleListener.class);
        verify(engine, atMostOnce()).addLifecycleListener(captor.capture());
        return captor.getAllValues().isEmpty() ? null : captor.getValue();
    }
}
