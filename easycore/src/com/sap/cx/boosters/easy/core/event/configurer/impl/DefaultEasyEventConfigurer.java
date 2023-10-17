package com.sap.cx.boosters.easy.core.event.configurer.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.configurer.EasyEventConfigurer;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.platform.cluster.PingBroadcastHandler;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang.BooleanUtils;

import java.util.Collection;
import java.util.Date;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

public class DefaultEasyEventConfigurer implements EasyEventConfigurer {

    private ClusterService clusterService;

    private UserService userService;

    private KeyGenerator easyEventIdGenerator;

    private String masterNodeGroup;

    /**
     * @param event the easy event
     */
    @Override
    public void configure(EasyEventModel event) {
        validateParameterNotNull(event, "event can not be null");
        validateParameterNotNull(event.getType(), "event type can not be null");
        validateParameterNotNull(event.getRepository(), "event must belong to an easy repository.");

        event.setCode(easyEventIdGenerator.generate().toString());
        setNodeInfo(event);

        if (clusterService.isClusteringEnabled()) {
            var pingHandler = PingBroadcastHandler.getInstance();
            var nodes = pingHandler.getNodes();
            event.setClusterSizeOnEventCreation(CollectionUtils.size(nodes));
        }

        if (null != event.getExtension()) {
            populateRevisionAndVersionForEvent(event);
        }
        event.setStart(new Date());
        event.setUser(userService.getCurrentUser());
    }

    private void populateRevisionAndVersionForEvent(EasyEventModel easyEvent) {
        if (easyEvent.getType() == EasyEventTypeEnum.UNINSTALL_EXTENSION || easyEvent.getType() == EasyEventTypeEnum.REINSTALL_EXTENSION) {
            easyEvent.setRepositoryRevision(easyEvent.getExtension().getRevision().get(ExtensionVersionType.INSTALLED));
            easyEvent.setExtensionVersion(easyEvent.getExtension().getVersion().get(ExtensionVersionType.INSTALLED));
        } else {
            easyEvent.setRepositoryRevision(easyEvent.getExtension().getRevision().get(ExtensionVersionType.AVAILABLE));
            easyEvent.setExtensionVersion(easyEvent.getExtension().getVersion().get(ExtensionVersionType.AVAILABLE));
        }
    }

    private void setNodeInfo(EasyEventModel event) {
        if (clusterService.isClusteringEnabled()) {
            // No need to set node info for event in cluster for startup as it will be set on master node by task engine
            if (!BooleanUtils.isTrue(event.getStartup())) {
                event.setMasterNodeId(String.valueOf(clusterService.getClusterId()));
                Collection<String> clusterGroups = clusterService.getClusterGroups();
                event.setMasterNodeType(clusterGroups.stream().filter(masterNodeGroup::equals).findFirst().orElse(clusterGroups.stream().findFirst().orElse("unknown")));
            }
        } else {
            event.setMasterNodeId(String.valueOf(0));
            event.setMasterNodeType(EasyCoreConstants.LOCAL);
        }
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    public void setEasyEventIdGenerator(KeyGenerator easyEventIdGenerator) {
        this.easyEventIdGenerator = easyEventIdGenerator;
    }

    public void setMasterNodeGroup(String masterNodeGroup) {
        this.masterNodeGroup = masterNodeGroup;
    }
}
