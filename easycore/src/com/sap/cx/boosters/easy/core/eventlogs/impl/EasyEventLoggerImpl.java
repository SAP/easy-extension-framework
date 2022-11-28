/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.eventlogs.impl;

import com.sap.cx.boosters.easy.core.eventlogs.EasyEventLogger;
import com.sap.cx.boosters.easy.core.model.EasyEventLogModel;
import com.sap.cx.boosters.easycore.eventlogs.data.EventLogMessage;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogContext;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogType;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

/**
 * The type Easy event logger.
 */
public class EasyEventLoggerImpl implements EasyEventLogger {

    private ConfigurationService configurationService;

    private DefaultGenericDao<EasyEventLogModel> easyEventLogGenericDao;


    @Override
    public boolean shouldLog() {
        return configurationService.getConfiguration().getBoolean("easy.eventlogs.enabled", true);
    }

    @Override
    public boolean shouldLogOnStartup() {
        return configurationService.getConfiguration().getBoolean("easy.eventlogs.on.startup.enabled", false);
    }

    @Override
    public void logEvent(EasyEventLogContext context, EasyEventLogType logType, EventLogMessage message) {
        validateParameterNotNull(context, "Parameter context must not be null");
        if (context == EasyEventLogContext.REPOSITORY) {
            this.logForRepository(logType, message);
        }
    }

    private void logForRepository(EasyEventLogType logType, EventLogMessage message) {
        validateParameterNotNull(logType, "Parameter logType must not be null");
        if (logType == EasyEventLogType.START) {
            this.logStartForRepository(message);
        } else if (logType == EasyEventLogType.END) {
            this.logEndForRepository(message);
        } else {
            this.logUpdateForRepository(message);
        }
    }

    private void logForExtension(EasyEventLogType logType, EventLogMessage message) {
        validateParameterNotNull(logType, "Parameter logType must not be null");
        if (logType == EasyEventLogType.START) {
            this.logStartForExtension(message);
        } else if (logType == EasyEventLogType.END) {
            this.logEndForExtension(message);
        } else {
            this.logUpdateForExtension(message);
        }
    }

    private void logStartForExtension(EventLogMessage message) {
    }

    private void logStartForRepository(EventLogMessage message) {

    }

    private void logUpdateForExtension(EventLogMessage message) {
    }

    private void logUpdateForRepository(EventLogMessage message) {
    }

    private void logEndForExtension(EventLogMessage message) {
    }

    private void logEndForRepository(EventLogMessage message) {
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
}
