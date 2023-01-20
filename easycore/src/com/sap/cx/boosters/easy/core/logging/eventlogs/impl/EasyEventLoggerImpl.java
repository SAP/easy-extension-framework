/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.logging.eventlogs.impl;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.StdDateFormat;
import com.sap.cx.boosters.easy.core.logging.eventlogs.EasyEventLogger;
import com.sap.cx.boosters.easy.core.model.EasyEventLogModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easycore.data.EasyEventData;
import com.sap.cx.boosters.easycore.eventlogs.data.EventLogMessage;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogContext;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogType;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.tx.Transaction;
import de.hybris.platform.util.Config;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.CollectionUtils;

import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

/**
 * The type Easy event logger.
 */
public class EasyEventLoggerImpl implements EasyEventLogger {

    private static final Logger LOG = LoggerFactory.getLogger(EasyEventLoggerImpl.class);

    private ConfigurationService configurationService;

    private UserService userService;

    private ClusterService clusterService;

    private ModelService modelService;

    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    private GenericDao<EasyEventLogModel> easyEventLogGenericDao;

    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    @Override
    public boolean shouldLog() {
        boolean logEasyEvents = configurationService.getConfiguration().getBoolean("easy.eventlogs.enabled", true);
        if (userService.isAnonymousUser(userService.getCurrentUser())) {
            return logEasyEvents && shouldLogOnStartup();
        } else {
            return logEasyEvents;
        }
    }

    @Override
    public boolean shouldLogOnStartup() {
        return configurationService.getConfiguration().getBoolean("easy.eventlogs.on.startup.enabled", false);
    }

    @Override
    public void logEvent(EasyEventLogContext context, EasyEventLogType logType, EventLogMessage message) {
        validateParameterNotNull(context, "Parameter context must not be null");
        logEventToLogger(context, message);
        if (shouldLog()) {
            if (context == EasyEventLogContext.REPOSITORY) {
                this.logForRepository(logType, message);
            } else {
                this.logForExtension(logType, message);
            }
        }
    }

    private void logForRepository(EasyEventLogType logType, EventLogMessage message) {
        validateParameterNotNull(logType, "Parameter logType must not be null");
        this.logStartForRepository(message);
    }

    private void logForExtension(EasyEventLogType logType, EventLogMessage message) {
        validateParameterNotNull(logType, "Parameter logType must not be null");
        if (logType == EasyEventLogType.START) {
            this.logStartForExtension(message);
        } else {
            this.logUpdateForExtension(message);
        }
    }

    private void logStartForExtension(EventLogMessage message) {
        List<EasyExtensionModel> extensions =
                easyExtensionGenericDao.find(Collections.singletonMap(EasyExtensionModel.ID,
                        message.getContextIdentifier()));
        EasyRepositoryModel repository = extensions.get(0).getRepository();
        logStart(message, repository);
    }

    private void logEventToLogger(EasyEventLogContext context, EventLogMessage message) {
        if (null == message.getError()) {
            LOG.info("{} [{}] - {}", context, message.getContextIdentifier(), message.getMessage());
        } else {
            LOG.error("{} [{}] - {}", context, message.getContextIdentifier(), message.getMessage(), message.getError());
        }

    }

    private void logStartForRepository(EventLogMessage message) {

        List<EasyRepositoryModel> repositories =
                repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE,
                        message.getContextIdentifier()));
        EasyRepositoryModel repository = repositories.get(0);

        logStart(message, repository);
    }

    private void logStart(EventLogMessage message, EasyRepositoryModel repository) {
        EasyEventLogModel logEvent = modelService.create(EasyEventLogModel.class);
        logEvent.setGlobalDeploymentId(message.getGlobalEventId());
        logEvent.setDeploymentId(message.getLocalEventId());
        logEvent.setUser(userService.getCurrentUser());
        if (repository instanceof EasyGitRepositoryModel) {
            EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repository;
            logEvent.setBranch(gitRepository.getBranch());
            // logEvent.setCommit(easyGitService.getCommitId(repository.getLocation()));
        }
        logEvent.setDate(Calendar.getInstance().getTime());
        if (clusterService.isClusteringEnabled()) {
            logEvent.setClusterGroups(StringUtils.join(clusterService.getClusterGroups(), ","));
            logEvent.setClusterId(clusterService.getClusterId());
        }
        modelService.save(logEvent);
    }

    private void logUpdateForExtension(EventLogMessage message) {
        EasyEventLogModel logEvent = getEventLog(message.getGlobalEventId(), message.getLocalEventId());
        if (null != logEvent) {
            if (null == message.getError()) {
                updateEasyEvents(message.getContextIdentifier(), logEvent, "SUCCESS",
                        message.getMessage());
            } else {
                updateEasyEvents(message.getContextIdentifier(), logEvent, "ERROR",
                        String.format("%s. %s", message.getMessage(), message.getError().getMessage()));
            }
        }
    }

    private void updateEasyEvents(String easyExtensionId, EasyEventLogModel logEvent, String status,
                                  String message) {
        if (null == easyExtensionId) {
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

            var easyEvents = new HashSet<EasyEventData>();
            var mapper = new ObjectMapper();
            mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            mapper.setDateFormat(new StdDateFormat().withColonInTimeZone(true));
            if (StringUtils.isNotEmpty(events)) {
                easyEvents = mapper.readValue(events, mapper.getTypeFactory().constructCollectionType(Set.class,
                        EasyEventData.class));
            }

            var easyEventData = getEvent(easyExtensionId, easyEvents);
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

    private EasyEventData getEvent(String easyExtensionName, Set<EasyEventData> easyEvents) {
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

    private EasyEventLogModel getEventLog(String globalId, String localId) {
        Map<String, String> params = new HashMap<>();
        if (StringUtils.isNotBlank(globalId)) {
            params.put(EasyEventLogModel.GLOBALDEPLOYMENTID, globalId);
        }
        if (StringUtils.isNotBlank(localId)) {
            params.put(EasyEventLogModel.DEPLOYMENTID, localId);
        }
        List<EasyEventLogModel> eventLogs = easyEventLogGenericDao.find(params);
        return CollectionUtils.isEmpty(eventLogs) ? null : eventLogs.get(0);
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configuration service
     */
    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    /**
     * Sets user service.
     *
     * @param userService the user service
     */
    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    /**
     * Sets cluster service.
     *
     * @param clusterService the cluster service
     */
    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    /**
     * Sets model service.
     *
     * @param modelService the model service
     */
    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    /**
     * Sets repository generic dao.
     *
     * @param repositoryGenericDao the repository generic dao
     */
    public void setRepositoryGenericDao(GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    /**
     * Sets easy event log generic dao.
     *
     * @param easyEventLogGenericDao the easy event log generic dao
     */
    public void setEasyEventLogGenericDao(GenericDao<EasyEventLogModel> easyEventLogGenericDao) {
        this.easyEventLogGenericDao = easyEventLogGenericDao;
    }

    /**
     * Sets easy extension generic dao.
     *
     * @param easyExtensionGenericDao the easy extension generic dao
     */
    public void setEasyExtensionGenericDao(GenericDao<EasyExtensionModel> easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }
}
