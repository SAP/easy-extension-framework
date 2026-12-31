package com.sap.cx.boosters.easy.core.event.configurer.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.configurer.EasyLocalEventConfigurer;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperations;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.INIT;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.LOCAL;
import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

public class DefaultEasyLocalEventConfigurer implements EasyLocalEventConfigurer {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyLocalEventConfigurer.class);

    private ClusterService clusterService;

    private String masterNodeGroup;

    /**
     * @param localEvent the local event to configure
     */
    @Override
    public void configure(final EasyLocalEventModel localEvent) {
        validateParameterNotNull(localEvent, "local event can not be null");
        validateParameterNotNull(localEvent.getGlobalEvent(), "local event must belong to a global event.");
        this.preConfigure(localEvent);
        if (localEvent.getGlobalEvent().getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
            this.configureForUpdateRepository(localEvent);
        } else if (localEvent.getGlobalEvent().getType() == EasyEventTypeEnum.INSTALL_EXTENSION) {
            this.configureForInstallation(localEvent);
        } else if (localEvent.getGlobalEvent().getType() == EasyEventTypeEnum.REINSTALL_EXTENSION) {
            this.configureForReInstallation(localEvent);
        } else if (localEvent.getGlobalEvent().getType() == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            this.configureForUnInstallation(localEvent);
        } else if (EasyRepositoryOperations.isRepositoryOperation(localEvent.getGlobalEvent().getType())) {
            LOG.debug("The local event '{}' for all extensions of a repository needs no configuration.", localEvent.getCode());
        } else {
            throw new UnsupportedOperationException("Unknown type of event");
        }
    }

    private void preConfigure(final EasyLocalEventModel localEvent) {
        if (clusterService.isClusteringEnabled()) {
            localEvent.setNodeId(String.valueOf(clusterService.getClusterId()));
            final var groups = clusterService.getClusterGroups();
            if (groups.contains(masterNodeGroup)) {
                localEvent.setNodeType(masterNodeGroup);
            } else if (!groups.isEmpty()) {
                localEvent.setNodeType(groups.iterator().next());
            } else {
                LOG.warn("Cluster node {} has no cluster groups configured — defaulting node type to 'worker'.", clusterService.getClusterId());
                localEvent.setNodeType("worker");
            }
        } else {
            localEvent.setNodeId(String.valueOf(0));
            localEvent.setNodeType(Boolean.TRUE.equals(localEvent.getGlobalEvent().getInit()) ? INIT : LOCAL);
        }
        localEvent.setCode(String.format(EasyCoreConstants.LOCAL_EVENT_CODE_FORMAT, localEvent.getGlobalEvent().getCode(), localEvent.getNodeId()));
    }

    protected void configureForUpdateRepository(final EasyLocalEventModel localEvent) {
        LOG.debug("Configuring local event '{}' for update repository event...", localEvent.getCode());
        // Add any configurations for update repository event
        LOG.debug("Configured local event '{}' for update repository event.", localEvent.getCode());
    }

    protected void configureForInstallation(final EasyLocalEventModel localEvent) {
        LOG.debug("Configuring local event '{}' for install extension...", localEvent.getCode());
        // Add any configurations for install event
        LOG.debug("Configured local event '{}' for install extension.", localEvent.getCode());
    }

    protected void configureForReInstallation(final EasyLocalEventModel localEvent) {
        LOG.debug("Configuring local event '{}' for reinstall extension...", localEvent.getCode());
        // Add any configurations for update event
        LOG.debug("Configured local event '{}' for reinstall extension.", localEvent.getCode());
    }

    protected void configureForUnInstallation(final EasyLocalEventModel localEvent) {
        LOG.debug("Configuring local event '{}' for uninstall extension...", localEvent.getCode());
        // Add any configurations for uninstall event
        LOG.debug("Configured local event '{}' for uninstall extension.", localEvent.getCode());
    }

    public void setClusterService(final ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setMasterNodeGroup(final String masterNodeGroup) {
        this.masterNodeGroup = masterNodeGroup;
    }

}
