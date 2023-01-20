/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.history;

import com.sap.cx.boosters.easy.core.data.EasyExtension;

import java.util.Properties;

/**
 * The interface Properties history manager.
 */
public interface PropertiesHistoryManager {

    /**
     * Log to history.
     *
     * @param easyExtension the easy extension
     * @param key           the key
     * @param value         the value
     */
    void logToHistory(EasyExtension easyExtension, String key, Object value);

    /**
     * Restore from history.
     *
     * @param easyExtension the easy extension
     * @param key           the key
     */
    void restoreFromHistory(EasyExtension easyExtension, String key);

}
