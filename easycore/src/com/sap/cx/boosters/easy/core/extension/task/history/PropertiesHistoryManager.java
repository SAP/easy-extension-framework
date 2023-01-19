package com.sap.cx.boosters.easy.core.extension.task.history;

import com.sap.cx.boosters.easy.core.data.EasyExtension;

import java.util.Properties;

public interface PropertiesHistoryManager {

    void logToHistory(EasyExtension easyExtension, String key, Object value);

    void restoreFromHistory(EasyExtension easyExtension, String key);

}
