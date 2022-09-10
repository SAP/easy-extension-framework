/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.hook.impl;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.StdDateFormat;
import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyEventLogModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtRedeploymentHook;
import com.sap.cx.boosters.easycore.data.EasyEventData;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.exceptions.AmbiguousIdentifierException;
import de.hybris.platform.servicelayer.exceptions.ModelLoadingException;
import de.hybris.platform.servicelayer.exceptions.ModelNotFoundException;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.tx.Transaction;
import de.hybris.platform.util.Config;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Optional;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH;

public class EasyExtRedeploymentEventLogHook implements EasyExtRedeploymentHook {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtRedeploymentEventLogHook.class);
    public static final String WARN_MESSAGE = "No global deployment found for local deployment id '{}'. Skipping updates...";
    public static final String LOG_FORMAT = "Easy Log Event [Global Deployment id: {}, Local Deployment id: {}, User: {}, Date: {}, status: {}, branch: {}, commit: {}, cluster id: {}, cluster node groups: {}, additionalInfo: {}";

    private ClusterService clusterService;

    private UserService userService;

    private ModelService modelService;

    private EasyGitService easyGitService;

    private boolean logEasyEvents;

    private boolean logStartupEasyEvents;

    private ConfigurationService configurationService;

    private FlexibleSearchService flexibleSearchService;

    @Override
    public void beforeDeploy(String deploymentId, String globalDeploymentId) {
        if (shouldLog()) {
            EasyEventLogModel logEvent = getForDeploymentId(deploymentId);
            logEvent.setGlobalDeploymentId(globalDeploymentId);
            logEvent.setUser(userService.getCurrentUser());
            logEvent.setBranch(configurationService.getConfiguration().getString(CONFIG_EASY_REPOSITORY_BRANCH));
            logEvent.setCommit(easyGitService.getCommitId(easyGitService.getEasyExtensionsDir()));
            logEvent.setDate(Calendar.getInstance().getTime());
            if (clusterService.isClusteringEnabled()) {
                logEvent.setClusterGroups(StringUtils.join(clusterService.getClusterGroups(), ","));
                logEvent.setClusterId(clusterService.getClusterId());
            }
            modelService.save(logEvent);
            logEventToLogger(logEvent);
        }
    }

    @Override
    public void beforeExtensionDeploy(String deploymentId, EasyExtension easyExtension) {
        EasyEventLogModel logEvent = getForDeploymentId(deploymentId);
        if (modelService.isNew(logEvent)) {
            LOG.warn(WARN_MESSAGE, deploymentId);
        } else {
            updateEasyEvents(easyExtension, logEvent, "STARTED", "Easy deployment started for easy extension " + easyExtension.getName());
            logEventToLogger(logEvent);
        }
    }

    @Override
    public void afterExtensionDeployed(String deploymentId, EasyExtension easyExtension) {
        EasyEventLogModel logEvent = getForDeploymentId(deploymentId);
        if (modelService.isNew(logEvent)) {
            LOG.warn(WARN_MESSAGE, deploymentId);
        } else {
            updateEasyEvents(easyExtension, logEvent, "SUCCESS", "Easy deployment completed for easy extension " + easyExtension.getName());
            logEventToLogger(logEvent);
        }
    }

    private EasyEventLogModel getForDeploymentId(String deploymentId) {
        EasyEventLogModel easyEventLog = modelService.create(EasyEventLogModel.class);
        easyEventLog.setDeploymentId(deploymentId);
        try {
            easyEventLog = flexibleSearchService.getModelByExample(easyEventLog);
        } catch (ModelNotFoundException | UnknownIdentifierException | ModelLoadingException |
                 AmbiguousIdentifierException exception) {
            LOG.debug("Error occurred while searching easy event log for deployment id '{}'", deploymentId, exception);
        }
        return easyEventLog;
    }

    @Override
    public void afterException(String deploymentId, EasyExtension easyExtension, EasyCoreException exception) {
        EasyEventLogModel logEvent = getForDeploymentId(deploymentId);
        if (modelService.isNew(logEvent)) {
            LOG.warn(WARN_MESSAGE, deploymentId);
        } else {
            updateEasyEvents(easyExtension, logEvent, "ERROR", exception.getMessage());
            LOG.error(LOG_FORMAT, logEvent.getGlobalDeploymentId(), logEvent.getDeploymentId(), logEvent.getUser().getUid(), logEvent.getDate(), logEvent.getStatus(), logEvent.getBranch(), logEvent.getCommit(), logEvent.getClusterId(), logEvent.getClusterGroups(), logEvent.getEventData(), exception);
        }
    }

    private void logEventToLogger(EasyEventLogModel logEvent) {
        LOG.info(LOG_FORMAT, logEvent.getGlobalDeploymentId(), logEvent.getDeploymentId(), logEvent.getUser().getUid(), logEvent.getDate(), logEvent.getStatus(), logEvent.getBranch(), logEvent.getCommit(), logEvent.getClusterId(), logEvent.getClusterGroups(), logEvent.getEventData());
    }

    private void updateEasyEvents(EasyExtension easyExtension, EasyEventLogModel logEvent, String status,
                                  String message) {
        if (null == easyExtension) {
            LOG.warn("Additional information update is only available for extension deployments");
            return;
        }
        final var transaction = Transaction.current();
        try {
            transaction.begin();
            if (!Config.isHSQLDBUsed()) {
                modelService.lock(logEvent.getPk());
            }
            if (!modelService.isUpToDate(logEvent)) {
                modelService.refresh(logEvent);
            }
            String events = logEvent.getEventData();

            var easyEvents = new ArrayList<EasyEventData>();
            var mapper = new ObjectMapper();
            mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            mapper.setDateFormat(new StdDateFormat().withColonInTimeZone(true));
            if (StringUtils.isNotEmpty(events)) {
                easyEvents = mapper.readValue(events, mapper.getTypeFactory().constructCollectionType(List.class, EasyEventData.class));
            }

            var easyEventData = getEvent(easyExtension.getName(), easyEvents);
            easyEventData.setStatus(status);
            easyEventData.setMessage(message);
            easyEvents.add(easyEventData);

            mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
            events = mapper.writeValueAsString(easyEvents);

            logEvent.setEventData(events);
            modelService.save(logEvent);
            transaction.commit();
        } catch (final Exception e) {
            transaction.rollback();
        }
    }

    private EasyEventData getEvent(String easyExtensionName, List<EasyEventData> easyEvents) {
        Optional<EasyEventData> easyEventOptional = easyEvents.stream().filter(event -> easyExtensionName.equals(event.getExtensionName())).findAny();
        var date = Calendar.getInstance().getTime();
        EasyEventData easyEventData;
        if (easyEventOptional.isPresent()) {
            easyEventData = easyEventOptional.get();
            easyEventData.setEnd(date);
        } else {
            easyEventData = new EasyEventData();
            easyEventData.setExtensionName(easyExtensionName);
            easyEventData.setStart(date);
        }
        return easyEventData;
    }

    private boolean shouldLog() {
        if (userService.isAnonymousUser(userService.getCurrentUser())) {
            return logEasyEvents && logStartupEasyEvents;
        } else {
            return logEasyEvents;
        }
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyGitService(EasyGitService easyGitService) {
        this.easyGitService = easyGitService;
    }

    public void setLogEasyEvents(boolean logEasyEvents) {
        this.logEasyEvents = logEasyEvents;
    }

    public void setLogStartupEasyEvents(boolean logStartupEasyEvents) {
        this.logStartupEasyEvents = logStartupEasyEvents;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setFlexibleSearchService(FlexibleSearchService flexibleSearchService) {
        this.flexibleSearchService = flexibleSearchService;
    }

}
