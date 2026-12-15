package com.sap.cx.boosters.easy.core.event.processor;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;

public interface EasyLocalEventProcessor {

    void process(EasyLocalEventModel event) throws EasyCoreException;

}