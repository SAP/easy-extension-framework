package com.sap.cx.boosters.easy.core.event.processor;

import com.sap.cx.boosters.easy.core.model.EasyEventModel;

public interface EasyEventProcessor {

    void process(EasyEventModel event);

    void processSynchronously(EasyEventModel event);

    void scheduleForClusterProcessing(EasyEventModel event);

    void publishLocally(EasyEventModel easyEvent);

    void publishOnRemainingNodes(EasyEventModel easyEvent);
}
