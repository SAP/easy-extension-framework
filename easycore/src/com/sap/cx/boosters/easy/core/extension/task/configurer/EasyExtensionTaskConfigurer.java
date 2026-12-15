package com.sap.cx.boosters.easy.core.extension.task.configurer;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;

public interface EasyExtensionTaskConfigurer {
    EasyExtensionTaskModel configure(EasyLocalEventModel event) throws EasyExtensionTaskConfigurationException;
}
