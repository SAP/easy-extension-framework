/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.setup;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;

import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;

/**
 * Responsible for updating all system repositories to their configured release and installing extensions that are
 * marked with {@code installOnInit=true}.
 */
public class EasySystemRepositoryInitializer {

    private static final Logger LOG = LoggerFactory.getLogger(EasySystemRepositoryInitializer.class);

    private EasyInstaller easyInstaller;
    private GenericDao<EasySystemGitRepositoryModel> systemRepositoryGenericDao;
    private EasyExtensionDao easyExtensionGenericDao;
    private EasyEventService easyEventService;
    private ModelService modelService;

    /**
     * Updates all system repositories to their configured release, then installs every extension that has
     * {@code installOnInit=true} and is not yet installed.
     */
    public void initializeSystemRepositories() {
        updateSystemRepositories();
        installOnInitExtensions();
    }

    private void updateSystemRepositories() {
        final List<EasySystemGitRepositoryModel> repos = systemRepositoryGenericDao.find(Collections.emptyMap());

        for (final EasySystemGitRepositoryModel repo : repos) {
            try {
                LOG.info("Updating system repository: {}", repo.getCode());
                final String eventCode = easyInstaller.updateRepository(repo.getCode(), false);
                markEventAsInit(eventCode);
            } catch (final EasyCoreException e) {
                LOG.error("Failed to update system repository '{}': {}", repo.getCode(), e.getMessage(), e);
                markEventAsInit(e.getEventId());
            }
        }
    }

    private void installOnInitExtensions() {
        final List<EasyExtensionModel> extensions = easyExtensionGenericDao.find(
                Map.of(EasyExtensionModel.INSTALLONINIT, Boolean.TRUE, EasyExtensionModel.INSTALLED, Boolean.FALSE));

        for (final EasyExtensionModel extension : extensions) {
            try {
                final String repoCode = extension.getRepository().getCode();
                LOG.info("Installing extension on init: {} from repository: {}", extension.getId(), repoCode);
                final String eventCode = easyInstaller.install(repoCode, extension.getId(), null, false);
                markEventAsInit(eventCode);
            } catch (final EasyCoreException e) {
                LOG.error("Failed to install extension '{}' on init: {}", extension.getId(), e.getMessage(), e);
            }
        }
    }

    private void markEventAsInit(final String eventCode) {
        if (eventCode == null) {
            return;
        }
        try {
            final EasyEventModel event = easyEventService.getEventForCode(eventCode);
            event.setInit(Boolean.TRUE);
            modelService.save(event);
        } catch (final Exception e) {
            LOG.warn("Could not mark event '{}' as init-triggered: {}", eventCode, e.getMessage());
        }
    }

    public void setEasyInstaller(final EasyInstaller easyInstaller) {
        this.easyInstaller = easyInstaller;
    }

    public void setSystemRepositoryGenericDao(final GenericDao<EasySystemGitRepositoryModel> systemRepositoryGenericDao) {
        this.systemRepositoryGenericDao = systemRepositoryGenericDao;
    }

    public void setEasyExtensionGenericDao(final EasyExtensionDao easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }

    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }
}
