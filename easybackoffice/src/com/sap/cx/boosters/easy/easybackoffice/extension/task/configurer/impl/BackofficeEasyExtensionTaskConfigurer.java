package com.sap.cx.boosters.easy.easybackoffice.extension.task.configurer.impl;

import com.sap.cx.boosters.easy.core.extension.task.configurer.impl.DefaultEasyExtensionTaskConfigurer;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.lang3.StringUtils;

public class BackofficeEasyExtensionTaskConfigurer extends DefaultEasyExtensionTaskConfigurer {

    private ConfigurationService configurationService;

    @Override
    public EasyExtensionTaskModel configure(EasyLocalEventModel event) throws EasyExtensionTaskConfigurationException {
        if(StringUtils.equals("<disabled>", configurationService.getConfiguration().getString("backoffice.webroot"))){
            throw new EasyExtensionTaskConfigurationException("task is not applicable for non backoffice nodes");
        }
        return super.configure(event);
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}
