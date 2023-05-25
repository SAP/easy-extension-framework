package com.sap.cx.boosters.easy.core.event.logger;

import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;

public interface EasyEventLogger {

    void logStart(String eventId);

    void logMessage(String eventId, EasyEventTask task, String message);

    void logError(String eventId, EasyEventTask task, Throwable throwable);

    void logEnd(String eventId);

    EasyEventLogData getLogsForEvent(String eventId);

}
