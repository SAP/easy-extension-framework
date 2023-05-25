package com.sap.cx.boosters.easy.core.event.logger;

import com.sap.cx.boosters.easy.core.enums.EasyEventTask;

public interface EasyEventLogger {

    void logStart(String eventId);

    void logMessage(String eventId, EasyEventTask task, String message);

    void logError(String eventId, EasyEventTask task, Throwable throwable);

    void logEnd(String eventId);

}
