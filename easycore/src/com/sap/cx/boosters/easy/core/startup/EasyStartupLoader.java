package com.sap.cx.boosters.easy.core.startup;

import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import de.hybris.platform.core.Registry;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventSender;
import de.hybris.platform.servicelayer.event.impl.EventScope;
import de.hybris.platform.servicelayer.tenant.TenantService;
import org.apache.catalina.LifecycleState;
import org.apache.catalina.Server;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.management.*;
import java.util.List;
import java.util.Set;

public class EasyStartupLoader {

    private static final Logger LOG = LoggerFactory.getLogger(EasyStartupLoader.class);

    private EasyStartupLoadingStatusHolder easyStartupLoadingStatusHolder;

    private EventSender eventSender;

    private TenantService tenantService;

    private ClusterService clusterService;

    private boolean activateMasterTenant = true;


    public void load() throws MalformedObjectNameException, ReflectionException, AttributeNotFoundException, InstanceNotFoundException, MBeanException {
        if (this.easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()) {
            return;
        }

        final MBeanServer mBeanServer = resolveMBeanServer();
        if (mBeanServer == null) {
            return;
        }

        final ObjectName name = new ObjectName("Catalina", "type", "Server");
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

    public void setActivateMasterTenant(final boolean activateMasterTenant) {
        this.activateMasterTenant = activateMasterTenant;
    }
}
