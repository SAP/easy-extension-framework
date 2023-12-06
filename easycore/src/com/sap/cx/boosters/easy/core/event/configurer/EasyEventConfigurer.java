package com.sap.cx.boosters.easy.core.event.configurer;

import com.sap.cx.boosters.easy.core.model.EasyEventModel;

public interface EasyEventConfigurer {

    void configure(EasyEventModel event);

    void updateMasterNodeInfo(EasyEventModel event);
}
