package com.sap.cx.boosters.easy.core.event.service;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;

import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

import java.util.List;

public interface EasyEventService {

    EasyEventModel getLatestEventForExtension(EasyExtensionModel extension);

    EasyEventModel getLatestEventForRepository(EasyRepositoryModel repository);

    EasyEventModel getEventForCode(String code);

    EasyEventModel updateMasterNodeInfo(EasyEventModel event);

    EasyEventModel createEvent(EasyRepositoryModel repository, EasyEventTypeEnum type);

    EasyEventModel createEvent(EasyExtensionModel extension, EasyEventTypeEnum type);

    List<EasyEventModel> createStartupEvents(List<EasyExtensionModel> extensions);

    EasyEventModel getLatestEvent(String repositoryCode, String extensionId);

    int getCompletionProgress(EasyEventModel source);

    List<EasyLocalEventLogData> getLatestNodeStatusForExtension(String repositoryCode, String extensionId);
}
