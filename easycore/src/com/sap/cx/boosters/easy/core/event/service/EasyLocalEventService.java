package com.sap.cx.boosters.easy.core.event.service;

import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;

public interface EasyLocalEventService {

    EasyLocalEventModel getEventForCode(String code);

    EasyLocalEventModel createEvent(EasyEventModel globalEvent);

}
