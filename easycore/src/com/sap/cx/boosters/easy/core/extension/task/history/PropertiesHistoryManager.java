/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.history;

import com.sap.cx.boosters.easy.core.data.EasyExtension;

import java.util.Properties;

/**
 * The Properties history manager maintains
 * <ul>
 *     <li>the history of properties changes by an easy extension while installation</li>
 *     <li>the ability to restore the properties changes with uninstallation of an easy extension</li>
 * </ul>
 */
public interface PropertiesHistoryManager {

    /**
     * Logs the properties changes to history.
     *
     * @param easyExtension the easy extension
     * @param key           the key of the property
     * @param value         the value of the property
     */
    void logToHistory(EasyExtension easyExtension, String key, Object value);

    /**
     * Restores the properties values from history.
     *
     * @param easyExtension the easy extension
     * @param key           the key of the property
     */
    void restoreFromHistory(EasyExtension easyExtension, String key);

}
