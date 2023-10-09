package com.sap.cx.boosters.easy.core.event.service;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

public interface EasyEventService {

    EasyEventModel getLatestEventForExtension(EasyExtensionModel extension);

    EasyEventModel getLatestEventForRepository(EasyRepositoryModel repository);

    EasyEventModel createEvent(EasyRepositoryModel repository, EasyEventTypeEnum type);

    EasyEventModel createEvent(EasyExtensionModel extension, EasyEventTypeEnum type);

}
