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
import java.util.Set;

public class EasyStartupLoader {

    private static final Logger LOG = LoggerFactory.getLogger(EasyStartupLoader.class);

    private EasyStartupLoadingStatusHolder easyStartupLoadingStatusHolder;

    private EventSender eventSender;

    private TenantService tenantService;

    private ClusterService clusterService;

    private boolean activateMasterTenant = true;


    public void load() throws MalformedObjectNameException, ReflectionException, AttributeNotFoundException, InstanceNotFoundException, MBeanException {
        if (!this.easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()) {
            MBeanServer mBeanServer = MBeanServerFactory.findMBeanServer(null).get(0);

            ObjectName name = new ObjectName("Catalina", "type", "Server");
            Set<ObjectName> foundObjectNames = mBeanServer.queryNames(name, null);
            if (foundObjectNames.isEmpty()) {
                LOG.warn("Catalina Server mbean is not found from MBean Server. Skipping easy extensions reload..");
            } else {
                Server server = (Server) mBeanServer.getAttribute(name, "managedResource");
                if (server.getState() == LifecycleState.STARTED) {
                    LOG.info("SAP Commerce Cloud Server is started. Reloading easy extensions...");
                    this.easyStartupLoadingStatusHolder.setEasyStartupLoadExecuted(true);
                    if(activateMasterTenant) {
                        Registry.activateMasterTenant();
                        JaloSession.getCurrentSession().activate();
                    }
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
                } else {
                    LOG.warn("Waiting for SAP Commerce Cloud Server startup before reloading easy extensions...");
                }
            }
        }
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
