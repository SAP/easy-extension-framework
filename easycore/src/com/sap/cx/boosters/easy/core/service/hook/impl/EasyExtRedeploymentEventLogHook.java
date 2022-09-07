/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.hook.impl;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyEventLogModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtRedeploymentHook;
import com.sap.cx.boosters.easycore.data.EasyEventData;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Calendar;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH;

public class EasyExtRedeploymentEventLogHook implements EasyExtRedeploymentHook {

    private static Logger LOG = LoggerFactory.getLogger(EasyExtRedeploymentEventLogHook.class);

    private ClusterService clusterService;

    private UserService userService;

    private ModelService modelService;

    private EasyGitService easyGitService;

    private boolean logEasyEvents;

    private boolean logStartupEasyEvents;

    private ConfigurationService configurationService;

    @Override
    public void beforeDeploy() {
        if(shouldLog()) {
            EasyEventLogModel logEvent = getBaseLogEvent(EasyEventType.DEPLOY_START);
            logEvent.setEventData(getEventDataJSON(getBaseEasyEvent()));
            modelService.save(logEvent);
            logEventToLogger(logEvent);
        }
    }

    @Override
    public void afterDeploy() {
        if(shouldLog()) {
            EasyEventLogModel logEvent = getBaseLogEvent(EasyEventType.DEPLOY_END);
            EasyEventData eventData = getBaseEasyEvent();
            eventData.setStatus("SUCCESS");
            eventData.setMessage("Easy extension(s) deployed.");
            logEvent.setEventData(getEventDataJSON(eventData));
            modelService.save(logEvent);
            logEventToLogger(logEvent);
        }
    }

    @Override
    public void afterException(EasyCoreException exception) {
        if (shouldLog()) {
            EasyEventLogModel logEvent = getBaseLogEvent(EasyEventType.DEPLOY_END);
            EasyEventData eventData = getBaseEasyEvent();
            eventData.setStatus("ERROR");
            eventData.setMessage(exception.getMessage());
            logEvent.setEventData(getEventDataJSON(eventData));
            modelService.save(logEvent);
            LOG.error("Easy Log Event [Event Type: {}, User: {}, Date: {}, additionalInfo: {}", logEvent.getEventType(), logEvent.getUser().getUid(), logEvent.getDate(), logEvent.getEventData());
        }
    }

    private void logEventToLogger(EasyEventLogModel logEvent) {
        LOG.info("Easy Log Event [Event Type: {}, User: {}, Date: {}, additionalInfo: {}", logEvent.getEventType(), logEvent.getUser().getUid(), logEvent.getDate(), logEvent.getEventData());
    }

    private EasyEventLogModel getBaseLogEvent(EasyEventType eventType) {
        EasyEventLogModel eventLog = modelService.create(EasyEventLogModel.class);
        eventLog.setEventType(eventType);
        eventLog.setUser(userService.getCurrentUser());
        eventLog.setDate(Calendar.getInstance().getTime());
        return eventLog;
    }

    private EasyEventData getBaseEasyEvent() {
        EasyEventData easyEventData = new EasyEventData();
        easyEventData.setBranch(configurationService.getConfiguration().getString(CONFIG_EASY_REPOSITORY_BRANCH));
        easyEventData.setCommit(easyGitService.getCommitId(easyGitService.getEasyExtensionsDir()));
        if(clusterService.isClusteringEnabled()) {
            easyEventData.setClusterGroups(clusterService.getClusterGroups());
            easyEventData.setClusterId(clusterService.getClusterId());
        }
        return easyEventData;
    }

    private String getEventDataJSON(EasyEventData easyEventData) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
            return mapper.writeValueAsString(easyEventData);
        } catch (JsonProcessingException exception) {
            LOG.error("Error occurred while converting event data to JSON", exception);
            return StringUtils.EMPTY;
        }
    }

    private boolean shouldLog(){
        if(userService.isAnonymousUser(userService.getCurrentUser())){
            return logEasyEvents && logStartupEasyEvents;
        }else{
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
}
