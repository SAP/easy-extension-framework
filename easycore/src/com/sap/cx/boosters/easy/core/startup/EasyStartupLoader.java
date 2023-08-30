package com.sap.cx.boosters.easy.core.startup;

import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import de.hybris.platform.core.Registry;
import de.hybris.platform.jalo.JaloSession;
import org.apache.catalina.LifecycleState;
import org.apache.catalina.Server;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.management.*;
import java.util.Set;

public class EasyStartupLoader {

    private static final Logger LOG = LoggerFactory.getLogger(EasyStartupLoader.class);

    private EasyStartupLoadingStatusHolder easyStartupLoadingStatusHolder;

    private EasyInstaller installer;

    public void loadInstalledEasyExtensions() throws MalformedObjectNameException, ReflectionException, AttributeNotFoundException, InstanceNotFoundException, MBeanException {
        if (!this.easyStartupLoadingStatusHolder.isEasyStartupLoadExecuted()) {
            MBeanServer mBeanServer = MBeanServerFactory.findMBeanServer(null).get(0);

            ObjectName name = new ObjectName("Catalina", "type", "Server");
            Set<ObjectName> foundObjectNames = mBeanServer.queryNames(name, null);
            if (foundObjectNames.isEmpty()) {
                LOG.warn("Catelina Server mbean is not found from MBean Server. Skipping easy extensions reload..");
            } else {
                Server server = (Server) mBeanServer.getAttribute(name, "managedResource");
                if (server.getState() == LifecycleState.STARTED) {
                    LOG.info("SAP Commerce Cloud Server is started. Reloading easy extensions...");
                    this.easyStartupLoadingStatusHolder.setEasyStartupLoadExecuted(true);
                    Registry.activateMasterTenant();
                    JaloSession.getCurrentSession().activate();
                    installer.reinstallOnStartup();
                } else {
                    LOG.warn("Waiting for SAP Commerce Cloud Server startup before reloading easy extensions...");
                }
            }
        }
    }

    public void setInstaller(EasyInstaller installer) {
        this.installer = installer;
    }

    public void setEasyStartupLoadingStatusHolder(EasyStartupLoadingStatusHolder easyStartupLoadingStatusHolder) {
        this.easyStartupLoadingStatusHolder = easyStartupLoadingStatusHolder;
    }
}
