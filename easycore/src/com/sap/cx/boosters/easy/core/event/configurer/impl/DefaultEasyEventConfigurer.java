package com.sap.cx.boosters.easy.core.event.configurer.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.configurer.EasyEventConfigurer;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.platform.cluster.PingBroadcastHandler;
import de.hybris.platform.core.Initialization;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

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
    public void configure(final EasyEventModel event) {
        validateParameterNotNull(event, "event can not be null");
        validateParameterNotNull(event.getType(), "event type can not be null");
        validateParameterNotNull(event.getRepository(), "event must belong to an easy repository.");

        event.setCode(easyEventIdGenerator.generate().toString());
        updateMasterNodeInfo(event);

        // During an initialization the extensions are installed right after the update of their repository, so it can't wait for
        // other nodes. The size stays 1 then
        if (clusterService.isClusteringEnabled() && !isInitializing()) {
            final var pingHandler = PingBroadcastHandler.getInstance();
            final var nodes = pingHandler.getNodes();
            event.setClusterSizeOnEventCreation(CollectionUtils.size(nodes));
        }

        if (null != event.getExtension()) {
            populateRevisionAndVersionForEvent(event);
        }
        event.setStart(new Date());
        event.setUser(userService.getCurrentUser());
    }

    @Override
    public void updateMasterNodeInfo(final EasyEventModel event) {
        if (clusterService.isClusteringEnabled()) {
            event.setMasterNodeType(masterNodeGroup);
        } else {
            event.setMasterNodeId(String.valueOf(0));
            event.setMasterNodeType(EasyCoreConstants.LOCAL);
        }
    }

    protected boolean isInitializing() {
        return Initialization.isCurrentTenantInitializing();
    }

    private void populateRevisionAndVersionForEvent(final EasyEventModel easyEvent) {
        if (easyEvent.getType() == EasyEventTypeEnum.UNINSTALL_EXTENSION || easyEvent.getType() == EasyEventTypeEnum.REINSTALL_EXTENSION) {
            easyEvent.setRepositoryRevision(easyEvent.getExtension().getRevision().get(ExtensionVersionType.INSTALLED));
            easyEvent.setExtensionVersion(easyEvent.getExtension().getVersion().get(ExtensionVersionType.INSTALLED));
            // In legacy mode there is no phase, and the revision is the name of the directory
            easyEvent.setInstalledPhase(StringUtils.defaultIfEmpty(easyEvent.getExtension().getCurrentPhase(),
                    easyEvent.getExtension().getRevision().get(ExtensionVersionType.INSTALLED)));
        } else {
            easyEvent.setRepositoryRevision(easyEvent.getExtension().getRevision().get(ExtensionVersionType.AVAILABLE));
            easyEvent.setExtensionVersion(easyEvent.getExtension().getVersion().get(ExtensionVersionType.AVAILABLE));
            easyEvent.setInstalledPhase(easyEvent.getExtension().getCurrentPhase());
        }
    }

    public void setClusterService(final ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setUserService(final UserService userService) {
        this.userService = userService;
    }

    public void setEasyEventIdGenerator(final KeyGenerator easyEventIdGenerator) {
        this.easyEventIdGenerator = easyEventIdGenerator;
    }

    public void setMasterNodeGroup(final String masterNodeGroup) {
        this.masterNodeGroup = masterNodeGroup;
    }
}
