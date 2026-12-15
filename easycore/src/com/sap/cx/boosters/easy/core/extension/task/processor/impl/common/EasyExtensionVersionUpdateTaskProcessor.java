/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.install.AbstractEasyExtensionGroovyTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.MapUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} to update the
 * installation status and installed version information after extension's installation/uninstallation.
 */
public class EasyExtensionVersionUpdateTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    /**
     * The logger instance for {@link EasyExtensionVersionUpdateTaskProcessor}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionVersionUpdateTaskProcessor.class);

    /**
     * Groovy task processors whose script-engine caches must be evicted on uninstall.
     */
    private List<AbstractEasyExtensionGroovyTaskProcessor> groovyTaskProcessors = Collections.emptyList();

    /**
     * The instance of {@link ModelService}
     */
    @Override
    protected void processTask(final EasyExtensionTaskModel task) {
        final EasyExtensionModel extension = getExtension(task);
        final EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing version update task for easy extension '{}' and repository '{}'", extension.getId(),
                repository.getCode());
        if (getEventType(task) == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            // Evict stale GroovyScriptEngine caches so the uninstalled extension's scripts
            // are released from memory and do not interfere with a future reinstall.
            groovyTaskProcessors.forEach(p -> p.evictCacheForExtension(extension.getId()));
            extension.setInstalled(false);
            getModelService().save(extension);
        } else {
            // Install/Upgrade extension scenario
            // Evict caches from the previous slot before promoting to the new one.
            // Without this, the next startup reinstall would reuse a GroovyScriptEngine
            // pointing at the now-inactive (old) flip/flop directory.
            groovyTaskProcessors.forEach(p -> p.evictCacheForExtension(extension.getId()));
            // Resolve the target (available) phase BEFORE mutating the revision map. Once the AVAILABLE revision
            // is copied into INSTALLED, getPhase() would see both revisions as equal and return the current
            // (old) phase instead of the flipped one, causing currentPhase to point at the wrong flip/flop folder.
            final String targetPhase = getEasyHelper().getPhase(extension, ExtensionVersionType.AVAILABLE);
            extension.setVersion(copyAvailableToInstalled(extension.getVersion()));
            extension.setEasyVersion(copyAvailableToInstalled(extension.getEasyVersion()));
            extension.setRevision(copyAvailableToInstalled(extension.getRevision()));
            updateLastInstalledRevision(extension);
            extension.setCurrentPhase(targetPhase);
            extension.setHash(copyAvailableToInstalled(extension.getHash()));
            extension.setInstalled(Boolean.TRUE);
            // Reset the priority marker that the uninstall interceptor set to -1 (exact sentinel), so that
            // a reinstalled extension participates in the normal priority ordering again.
            if (Integer.valueOf(-1).equals(extension.getPriority())) {
                extension.setPriority(0);
            }
            getModelService().save(extension);
        }
        LOG.info("Executed version update task for easy extension '{}' and repository '{}'", extension.getId(),
                repository.getCode());
    }

    /**
     * Copies the AVAILABLE entry into the INSTALLED entry and returns a new mutable EnumMap.
     * Never mutates the original map (which may be an unmodifiable view from the model).
     */
    private <V> Map<ExtensionVersionType, V> copyAvailableToInstalled(final Map<ExtensionVersionType, V> map) {
        if (map == null) {
            return null;
        }
        final Map<ExtensionVersionType, V> mutable = new EnumMap<>(map);
        mutable.put(ExtensionVersionType.INSTALLED, mutable.get(ExtensionVersionType.AVAILABLE));
        return mutable;
    }

    private void updateLastInstalledRevision(final EasyExtensionModel extension) {
        if (MapUtils.isNotEmpty(extension.getRevision()) && extension.getRevision().containsKey(ExtensionVersionType.INSTALLED)) {
            extension.setLastInstalledRevision(extension.getRevision().get(ExtensionVersionType.INSTALLED));
        }
    }

    public void setGroovyTaskProcessors(final List<AbstractEasyExtensionGroovyTaskProcessor> groovyTaskProcessors) {
        this.groovyTaskProcessors = groovyTaskProcessors != null ? groovyTaskProcessors : Collections.emptyList();
    }

}
