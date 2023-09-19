package com.sap.cx.boosters.easy.core.event.logger;

import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;

public interface EasyEventLogger {

    void logStart(String eventId, EasyEventTask task);

    void logMessage(String eventId, EasyEventTask task, String message);

    void logWarning(String eventId, EasyEventTask task, String message);

    void logError(String eventId, EasyEventTask task, Throwable throwable);

    void logEnd(String eventId, EasyEventTask task);

    EasyEventLogData getLogsForEvent(String eventId);

    EasyEventLogData getLatestLogs(String repositoryCode, String extensionId);

    EasyEventModel getLatestEvent(String repositoryCode, String extensionId);

    int getEventCompletionProgress(EasyEventModel event);
}
