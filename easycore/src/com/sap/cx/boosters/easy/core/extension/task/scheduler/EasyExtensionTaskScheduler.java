package com.sap.cx.boosters.easy.core.extension.task.scheduler;

import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;

public interface EasyExtensionTaskScheduler {
    void schedule(EasyLocalEventModel event);
}
