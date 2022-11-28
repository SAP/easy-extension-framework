/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.eventlogs;

import com.sap.cx.boosters.easycore.eventlogs.data.EventLogMessage;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogContext;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogType;

public interface EasyEventLogger {

    boolean shouldLog();

    boolean shouldLogOnStartup();

    void logEvent(EasyEventLogContext context, EasyEventLogType logType, EventLogMessage message);

}
