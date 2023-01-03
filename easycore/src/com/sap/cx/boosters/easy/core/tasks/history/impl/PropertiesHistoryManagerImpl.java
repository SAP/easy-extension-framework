package com.sap.cx.boosters.easy.core.tasks.history.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.tasks.history.PropertiesHistoryManager;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

public class PropertiesHistoryManagerImpl implements PropertiesHistoryManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(PropertiesHistoryManagerImpl.class);

    private static final Map<String, Map<String, Object>> EXTENSIONS_PROPERTIES_HISTORY = new ConcurrentHashMap<>();

    private ConfigurationService configurationService;

    @Override
    public void logToHistory(EasyExtension easyExtension, String key) {

        LOGGER.debug("Logging property value history for easy extension '{}'", easyExtension.getId());

        if(!EXTENSIONS_PROPERTIES_HISTORY.containsKey(easyExtension.getId())){
            EXTENSIONS_PROPERTIES_HISTORY.put(easyExtension.getId(), new ConcurrentHashMap<>());
        }

        Map<String, Object> extensionPropertiesHistory = EXTENSIONS_PROPERTIES_HISTORY.get(easyExtension.getId());

        extensionPropertiesHistory.putIfAbsent(key, configurationService.getConfiguration().getProperty(key));

        LOGGER.debug("Logged property value history for easy extension '{}'", easyExtension.getId());

    }

    /**
     * @param easyExtension
     * @param key
     */
    @Override
    public void restoreFromHistory(EasyExtension easyExtension, String key) {
        LOGGER.debug("Restoring property value history for easy extension '{}'", easyExtension.getId());
        Object historicalValue = null;
        if(EXTENSIONS_PROPERTIES_HISTORY.containsKey(easyExtension.getId())){
            Map<String, Object> extensionPropertiesHistory = EXTENSIONS_PROPERTIES_HISTORY.get(easyExtension.getId());
            historicalValue = extensionPropertiesHistory.get(key);
        }

        if(null== historicalValue){
            configurationService.getConfiguration().clearProperty(key);
        }else{
            configurationService.getConfiguration().setProperty(key, historicalValue);
        }

        LOGGER.debug("Restoring property value history for easy extension '{}'", easyExtension.getId());
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}
