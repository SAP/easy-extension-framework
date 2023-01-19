/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.logging.eventlogs;

import com.sap.cx.boosters.easycore.eventlogs.data.EventLogMessage;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogContext;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogType;

/**
 * The interface Easy event logger.
 */
public interface EasyEventLogger {

    /**
     * Should log boolean.
     *
     * @return the boolean
     */
    boolean shouldLog();

    /**
     * Should log on startup boolean.
     *
     * @return the boolean
     */
    boolean shouldLogOnStartup();

    /**
     * Log event.
     *
     * @param context the context
     * @param logType the log type
     * @param message the message
     */
    void logEvent(EasyEventLogContext context, EasyEventLogType logType, EventLogMessage message);

}
