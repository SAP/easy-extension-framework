package com.sap.cx.boosters.easy.core.startup;

import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import de.hybris.platform.core.Registry;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventSender;
import de.hybris.platform.servicelayer.event.impl.EventScope;
import de.hybris.platform.servicelayer.tenant.TenantService;
import org.apache.catalina.Lifecycle;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.LifecycleState;
import org.apache.catalina.Server;
import org.apache.catalina.Service;
import org.apache.catalina.connector.Connector;
import org.apache.commons.lang3.BooleanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.management.*;
import java.util.List;
import java.util.Set;

public class EasyStartupLoader {

    private static final Logger LOG = LoggerFactory.getLogger(EasyStartupLoader.class);

    private static final String CATALINA = "Catalina";

    private EasyStartupLoadingStatusHolder easyStartupLoadingStatusHolder;

    private EventSender eventSender;

    private TenantService tenantService;

    private ClusterService clusterService;

    private boolean activateMasterTenant = true;

    private long loadTimeoutSeconds;

    private boolean requiredEnabled = true;

    private EasyExtensionService easyExtensionService;

    /**
     * Makes Tomcat load the extensions before it accepts requests. Tomcat starts its engine with all web applications first, and
     * its connectors afterwards. So the extensions are loaded as soon as the engine has started, and the connectors wait for it.
     * If this is not possible, {@link #load()} does it later.
     */
    public void loadBeforeRequests() {
        if (loadTimeoutSeconds <= 0 || easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()) {
            return;
        }
        try {
            final MBeanServer mBeanServer = resolveMBeanServer();
            final Server server = mBeanServer == null ? null : resolveServer(mBeanServer, new ObjectName(CATALINA, "type", "Server"));
            if (server == null) {
                return;
            }
            for (final Service service : server.findServices()) {
                loadAfterStartOf(service.getContainer(), () -> closeConnectors(server));
            }
        } catch (final JMException exception) {
            LOG.warn("Easy extensions can't be loaded before the first request, they are loaded after the startup of the server.", exception);
        }
    }

    /**
     * @param stayOutOfService called if a required extension is not loaded
     */
    void loadAfterStartOf(final Lifecycle engine, final Runnable stayOutOfService) {
        if (engine != null && engine.getState() != LifecycleState.STARTED) {
            engine.addLifecycleListener(event -> {
                if (Lifecycle.AFTER_START_EVENT.equals(event.getType())) {
                    this.loadAndWait(stayOutOfService);
                }
            });
        }
    }

    /**
     * Runs in the thread that starts Tomcat, so nothing may be thrown from here.
     */
    private void loadAndWait(final Runnable stayOutOfService) {
        if (easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()) {
            return;
        }
        LOG.info("All web applications are started. Loading easy extensions before the server accepts requests...");
        easyStartupLoadingStatusHolder.setEasyStartupLoadExecuted(true);
        final Thread thread = Thread.currentThread();
        final ClassLoader originalClassLoader = thread.getContextClassLoader();
        thread.setContextClassLoader(EasyStartupLoader.class.getClassLoader());
        try {
            activateTenantIfRequired();
            publishStartupEventAndWait();
            final List<String> missingExtensions = findMissingRequiredExtensions();
            if (missingExtensions.isEmpty()) {
                LOG.info("The server can accept requests.");
            } else {
                LOG.error("This node stays out of service and accepts no requests, because required easy extensions are not loaded: {}. "
                        + "The reason is in the log above. Restart the node when it is fixed. "
                        + "To start it without them, set easy.startup.required.enabled=false.", missingExtensions);
                stayOutOfService.run();
            }
        } catch (final InterruptedException exception) {
            thread.interrupt();
        } catch (final Exception | LinkageError exception) {
            LOG.error("Easy extensions could not be loaded before the server accepts requests.", exception);
        } finally {
            if (activateMasterTenant) {
                JaloSession.deactivate();
                Registry.unsetCurrentTenant();
            }
            thread.setContextClassLoader(originalClassLoader);
        }
    }

    private void publishStartupEventAndWait() throws InterruptedException {
        try {
            publishStartupEvent();
        } catch (final RuntimeException exception) {
            LOG.error("The loading of easy extensions could not be started.", exception);
            return;
        }
        if (easyStartupLoadingStatusHolder.awaitEasyStartupLoadFinished(loadTimeoutSeconds)) {
            LOG.info("Loading of easy extensions has ended.");
        } else {
            LOG.error("Easy extensions are not loaded after {} seconds. The server does not wait any longer.", loadTimeoutSeconds);
        }
    }

    /**
     * If the extensions can't be read, the system is not initialized or not updated yet. It must start then, or it could not be
     * initialized or updated in HAC.
     */
    private List<String> findMissingRequiredExtensions() {
        if (!requiredEnabled) {
            return List.of();
        }
        try {
            return easyExtensionService.getInstalledExtensions().stream()
                    .filter(extension -> BooleanUtils.isTrue(extension.getRequiredForStartup()))
                    .filter(extension -> !easyStartupLoadingStatusHolder.isExtensionLoaded(extension))
                    .map(EasyExtensionModel::getId).toList();
        } catch (final RuntimeException exception) {
            LOG.error("Can't check if the required easy extensions are loaded. The server accepts requests.", exception);
            return List.of();
        }
    }

    /**
     * The connectors have their ports already, but do not answer yet. Without them, the ports are closed: a client is refused
     * and does not wait for an answer.
     */
    private static void closeConnectors(final Server server) {
        for (final Service service : server.findServices()) {
            for (final Connector connector : service.findConnectors()) {
                try {
                    connector.destroy();
                } catch (final LifecycleException exception) {
                    LOG.error("Failed to close {}", connector, exception);
                } finally {
                    service.removeConnector(connector);
                }
            }
        }
    }

    public void load() throws MalformedObjectNameException, ReflectionException, AttributeNotFoundException, InstanceNotFoundException, MBeanException {
        if (this.easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()) {
            return;
        }

        final MBeanServer mBeanServer = resolveMBeanServer();
        if (mBeanServer == null) {
            return;
        }

        final ObjectName name = new ObjectName(CATALINA, "type", "Server");
        final Server server = resolveServer(mBeanServer, name);
        if (server == null) {
            return;
        }

        if (server.getState() != LifecycleState.STARTED) {
            LOG.warn("Waiting for SAP Commerce Cloud Server startup before reloading easy extensions...");
            return;
        }

        LOG.info("SAP Commerce Cloud Server is started. Reloading easy extensions...");
        this.easyStartupLoadingStatusHolder.setEasyStartupLoadExecuted(true);
        activateTenantIfRequired();
        publishStartupEvent();
    }

    /**
     * Extensions are only of use in a server. An Ant task has none, and ends while they are being loaded.
     */
    public boolean isInServer() {
        try {
            for (final MBeanServer mBeanServer : MBeanServerFactory.findMBeanServer(null)) {
                if (!mBeanServer.queryNames(new ObjectName(CATALINA, "type", "Server"), null).isEmpty()) {
                    return true;
                }
            }
            return false;
        } catch (final JMException exception) {
            LOG.warn("Can't check if this is a server, it is treated as one.", exception);
            return true;
        }
    }

    /**
     * Returns the first available {@link MBeanServer}, or {@code null} if none is registered.
     */
    private MBeanServer resolveMBeanServer() {
        final List<MBeanServer> mBeanServers = MBeanServerFactory.findMBeanServer(null);
        if (mBeanServers.isEmpty()) {
            LOG.warn("No MBeanServer found. Skipping easy extensions reload.");
            return null;
        }
        return mBeanServers.getFirst();
    }

    /**
     * Returns the Catalina {@link Server} managed resource from the given {@link MBeanServer},
     * or {@code null} if the MBean is not present.
     */
    private Server resolveServer(final MBeanServer mBeanServer, final ObjectName name) throws ReflectionException, AttributeNotFoundException, InstanceNotFoundException, MBeanException {
        final Set<ObjectName> foundObjectNames = mBeanServer.queryNames(name, null);
        if (foundObjectNames.isEmpty()) {
            LOG.warn("Catalina Server mbean is not found from Mbean Server. Skipping easy extensions reload..");
            return null;
        }
        return (Server) mBeanServer.getAttribute(name, "managedResource");
    }

    /**
     * Activates the master tenant and current JaloSession when {@link #activateMasterTenant} is {@code true}.
     */
    private void activateTenantIfRequired() {
        if (activateMasterTenant) {
            Registry.activateMasterTenant();
            JaloSession.getCurrentSession().activate();
        }
    }

    /**
     * Builds and publishes an {@link EasyStartupEvent} scoped to the current tenant and cluster node.
     */
    private void publishStartupEvent() {
        final EasyStartupEvent event = new EasyStartupEvent();
        EventScope scope = event.getScope();
        if (scope == null) {
            scope = new EventScope();
            event.setScope(scope);
        }
        scope.setTenantId(this.tenantService.getCurrentTenantId());
        scope.setClusterId(this.clusterService.getClusterId());
        scope.setClusterIslandId(this.clusterService.getClusterIslandId());
        this.eventSender.sendEvent(event);
    }

    public void setEasyStartupLoadingStatusHolder(final EasyStartupLoadingStatusHolder easyStartupLoadingStatusHolder) {
        this.easyStartupLoadingStatusHolder = easyStartupLoadingStatusHolder;
    }

    public void setEventSender(final EventSender eventSender) {
        this.eventSender = eventSender;
    }

    public void setTenantService(final TenantService tenantService) {
        this.tenantService = tenantService;
    }

    public void setClusterService(final ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    /**
     * @param loadTimeoutSeconds the longest time to wait for the extensions before requests are accepted, 0 to not wait at all
     */
    public void setLoadTimeoutSeconds(final long loadTimeoutSeconds) {
        this.loadTimeoutSeconds = loadTimeoutSeconds;
    }

    /**
     * @param requiredEnabled false to accept requests also if a required extension is not loaded
     */
    public void setRequiredEnabled(final boolean requiredEnabled) {
        this.requiredEnabled = requiredEnabled;
    }

    public void setEasyExtensionService(final EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setActivateMasterTenant(final boolean activateMasterTenant) {
        this.activateMasterTenant = activateMasterTenant;
    }
}
