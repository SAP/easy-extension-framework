package com.sap.cx.boosters.easy.core.event.logger;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;

public interface EasyLogger {

    void logStart(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType);

    void logMessage(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType, String message);

    void logWarning(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType, String message);

    void logWarning(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType, Throwable throwable);

    void logError(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType, Throwable throwable);

    void logEnd(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType);

    EasyEventLogData getLogsForEvent(String eventId);

    EasyEventLogData getLatestEventDetails(String repositoryCode, String extensionId);

}
