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

        MBeanServer mBeanServer = resolveMBeanServer();
        if (mBeanServer == null) {
            return;
        }

        ObjectName name = new ObjectName("Catalina", "type", "Server");
        Server server = resolveServer(mBeanServer, name);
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
        List<MBeanServer> mBeanServers = MBeanServerFactory.findMBeanServer(null);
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
    private Server resolveServer(MBeanServer mBeanServer, ObjectName name) throws ReflectionException, AttributeNotFoundException, InstanceNotFoundException, MBeanException {
        Set<ObjectName> foundObjectNames = mBeanServer.queryNames(name, null);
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
        EasyStartupEvent event = new EasyStartupEvent();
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

    public void setEasyStartupLoadingStatusHolder(EasyStartupLoadingStatusHolder easyStartupLoadingStatusHolder) {
        this.easyStartupLoadingStatusHolder = easyStartupLoadingStatusHolder;
    }

    public void setEventSender(EventSender eventSender) {
        this.eventSender = eventSender;
    }

    public void setTenantService(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setActivateMasterTenant(boolean activateMasterTenant) {
        this.activateMasterTenant = activateMasterTenant;
    }
}
