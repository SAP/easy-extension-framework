package com.sap.cx.boosters.easy.core.event.configurer.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.configurer.EasyLocalEventConfigurer;
import com.sap.cx.boosters.easy.core.exception.EasyEventConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
    public void configure(EasyLocalEventModel localEvent) {
        validateParameterNotNull(localEvent, "local event can not be null");
        validateParameterNotNull(localEvent.getGlobalEvent(), "local event must belong to a global event.");
        validateParameterNotNull(localEvent.getGlobalEvent().getMasterNodeType(), "local event must belong to a global event that has a master node type assigned.");
        validateParameterNotNull(localEvent.getGlobalEvent().getType(), "local event must belong to a global event that has an event type assigned.");
        this.preConfigure(localEvent);
        if (localEvent.getGlobalEvent().getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
            this.configureForUpdateRepository(localEvent);
        } else if (localEvent.getGlobalEvent().getType() == EasyEventTypeEnum.INSTALL_EXTENSION) {
            this.configureForInstallation(localEvent);
        } else if (localEvent.getGlobalEvent().getType() == EasyEventTypeEnum.REINSTALL_EXTENSION) {
            this.configureForReInstallation(localEvent);
        } else if (localEvent.getGlobalEvent().getType() == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            this.configureForUnInstallation(localEvent);
        } else {
            throw new UnsupportedOperationException("Unknown type of event");
        }
    }

    private void preConfigure(EasyLocalEventModel localEvent) {
        if (clusterService.isClusteringEnabled()) {
            localEvent.setNodeId(String.valueOf(clusterService.getClusterId()));
            if (clusterService.getClusterGroups().contains(masterNodeGroup)) {
                localEvent.setNodeType(masterNodeGroup);
            } else {
                localEvent.setNodeType(clusterService.getClusterGroups().iterator().next());
            }
        } else {
            localEvent.setNodeId(String.valueOf(0));
            localEvent.setNodeType(LOCAL);
        }
        localEvent.setCode(String.format(EasyCoreConstants.LOCAL_EVENT_CODE_FORMAT, localEvent.getGlobalEvent().getCode(), localEvent.getNodeId()));
    }

    protected void configureForUpdateRepository(EasyLocalEventModel localEvent) {
        LOG.debug("Configuring local event '{}' for update repository event...", localEvent.getCode());
        // Add any configurations for update repository event
        LOG.debug("Configured local event '{}' for update repository event.", localEvent.getCode());
    }

    private void configureForInstallation(EasyLocalEventModel localEvent) {
        LOG.debug("Configuring local event '{}' for install extension...", localEvent.getCode());
        try {
            EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                    .withInitScriptEnabled(true).withInitPropertiesEnabled(true)
                    .withLoadBeansEnabled(true).withLocalEventId(localEvent.getCode())
                    .withGlobalEventId(localEvent.getGlobalEvent().getCode())
                    .withUserId(localEvent.getGlobalEvent().getUser().getUid());
            if (StringUtils.equals(localEvent.getNodeId(), localEvent.getGlobalEvent().getMasterNodeId())) {
                parameters.setInitImpexEnabled(true);
            }

            localEvent.setParameters(new ObjectMapper().writeValueAsString(parameters));

        } catch (JsonProcessingException exception) {
            throw new EasyEventConfigurationException("Failed to process json for the Easy Extension Action Parameters...", exception);
        }
        LOG.debug("Configured local event '{}' for install extension.", localEvent.getCode());
    }

    private void configureForReInstallation(EasyLocalEventModel localEvent) {
        LOG.debug("Configuring local event '{}' for reinstall extension...", localEvent.getCode());
        try {
            EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                    .withInitScriptEnabled(true).withInitPropertiesEnabled(true).withReinstall(true)
                    .withLoadBeansEnabled(true).withLocalEventId(localEvent.getCode())
                    .withGlobalEventId(localEvent.getGlobalEvent().getCode())
                    .withUserId(localEvent.getGlobalEvent().getUser().getUid());
            localEvent.setParameters(new ObjectMapper().writeValueAsString(parameters));
        } catch (JsonProcessingException exception) {
            throw new EasyEventConfigurationException("Failed to process json for the Easy Extension Action Parameters...", exception);
        }
        LOG.debug("Configured local event '{}' for reinstall extension.", localEvent.getCode());
    }

    private void configureForUnInstallation(EasyLocalEventModel localEvent) {
        LOG.debug("Configuring local event '{}' for uninstall extension...", localEvent.getCode());

        try {
            EasyExtensionActionParameters parameters =
                    EasyExtensionActionParameters.instance().withUninstall(true).withLocalEventId(localEvent.getCode())
                            .withGlobalEventId(localEvent.getGlobalEvent().getCode())
                            .withUserId(localEvent.getGlobalEvent().getUser().getUid());
            if (StringUtils.equals(localEvent.getNodeId(), localEvent.getGlobalEvent().getMasterNodeId())) {
                parameters.setInitImpexEnabled(true);
            }
            localEvent.setParameters(new ObjectMapper().writeValueAsString(parameters));
        } catch (JsonProcessingException exception) {
            throw new EasyEventConfigurationException("Failed to process json for the Easy Extension Action Parameters...", exception);
        }
        LOG.debug("Configured local event '{}' for uninstall extension.", localEvent.getCode());
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setMasterNodeGroup(String masterNodeGroup) {
        this.masterNodeGroup = masterNodeGroup;
    }

}
