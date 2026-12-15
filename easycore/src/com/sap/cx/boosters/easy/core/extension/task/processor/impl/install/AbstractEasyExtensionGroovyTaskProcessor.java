/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import groovy.util.GroovyScriptEngine;
import org.apache.commons.lang3.StringUtils;

import java.nio.file.Paths;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.DEFAULT_GROOVY_MAIN_SRC;

/**
 * The abstract implementation of groovy tasks to have common definition of src path retrieval
 */
public abstract class AbstractEasyExtensionGroovyTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    protected final Map<String, GroovyScriptEngine> groovyScriptEngineCache = new ConcurrentHashMap<>();

    /**
     * Gets groovy src extension path.
     *
     * @param easyExtension the easy extension
     * @param eventType     the event type
     * @param startup       whether this is a startup reinstall event
     * @return the groovy src extension path
     */
    protected String getGroovySrcExtensionPath(final EasyExtensionModel easyExtension, final EasyEventTypeEnum eventType, final boolean startup) {

        final String baseExtensionPath;

        if (eventType == EasyEventTypeEnum.REINSTALL_EXTENSION && startup) {
            // Startup reinstall: the copy step was skipped, so files are already in the installed (live) slot.
            baseExtensionPath = getEasyHelper().getInstallationDirectory(easyExtension);
        } else {
            // Fresh install or non-startup reinstall: CopyTaskProcessor has just written files to the
            // inactive (available) slot — read from there, not from the still-live old slot.
            baseExtensionPath = getEasyHelper().getAvailableVersionDirectory(easyExtension);
        }

        final String groovyMainPath = Optional.ofNullable(easyExtension.getGroovyMainPath()).orElse(DEFAULT_GROOVY_MAIN_SRC);

        if (StringUtils.isNotBlank(groovyMainPath)) {
            return Paths.get(baseExtensionPath, groovyMainPath).toString();
        }

        return baseExtensionPath;

    }

    /**
     * Evicts the cached {@link GroovyScriptEngine} entries for the given extension.
     * Should be called on uninstallation to prevent memory leaks.
     *
     * @param extensionId the extension id whose cache entries should be removed
     */
    public void evictCacheForExtension(final String extensionId) {
        groovyScriptEngineCache.keySet().removeIf(key -> key.startsWith(extensionId + "-"));
    }

}
