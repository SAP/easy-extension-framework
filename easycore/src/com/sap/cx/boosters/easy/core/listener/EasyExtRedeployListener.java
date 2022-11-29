/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.listener;

import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionInstaller;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.configuration.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Map;


/**
 * The type Easy ext redeploy listener.
 */
public class EasyExtRedeployListener extends AbstractEventListener<EasyExtensionUpdateEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
    private static final String CLUSTER_ID = "cluster.id";

    private ConfigurationService configurationService;

    private EasyExtensionService easyExtensionService;

    private GenericDao<RepositoryModel> repositoryDao;

    private EasyExtensionInstaller easyExtensionInstaller;

    private UserService userService;


    /**
     * This method is called by and processes the given event.
     *
     * @param event the event to be processed
     */
    @Override
    protected void onEvent(final EasyExtensionUpdateEvent event) {
        final Configuration c = configurationService.getConfiguration();
        if (event.getClusterId().equals(c.getString(CLUSTER_ID))) {
            //For the same node id, no action required.
            return;
        }

        final List<RepositoryModel> repoList = repositoryDao.find(Map.of(RepositoryModel.CODE, event.getRepoCode()));
        repoList.stream().findFirst().ifPresent(repo -> {
            try {
                if (event.getEventType().equals(UpdateEventType.CONFIG_UPDATE)) {
                    easyExtensionService.updateRepository(repo.getCode());
                } else {
                    if (null != event.getEventOwner()) {
                        userService.setCurrentUser(userService.getUserForUID(event.getEventOwner()));
                    }
                    if (event.getEventType().equals(UpdateEventType.REDEPLOY_REPOSITORY)) {
                        easyExtensionService.reloadEasyExtensions(repo.getCode(), event.getGlobalDeploymentId());
                    } else if (event.getEventType() == UpdateEventType.REDEPLOY_EXTENSION) {
                        EasyExtensionReloadParameters parameters =
                                EasyExtensionReloadParameters.instance().withInitImpexEnabled(true).withInitScriptEnabled(true)
                                        .withInitPropertiesEnabled(true).withLoadBeansEnabled(true).withGlobalEventId(event.getGlobalDeploymentId());
                        easyExtensionInstaller.loadEasyExtension(repo.getCode(), event.getExtensionId(), parameters);
                    }
                }
            } catch (final Exception ex) {
                LOG.error("Error occurred while executing redeploy listener!", ex);
            }
        });
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configuration service
     */
    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    /**
     * Sets easy extension service.
     *
     * @param easyExtensionService the easy extension service
     */
    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    /**
     * Sets repository dao.
     *
     * @param repositoryDao the repository dao
     */
    public void setRepositoryDao(GenericDao<RepositoryModel> repositoryDao) {
        this.repositoryDao = repositoryDao;
    }

    /**
     * Sets easy extension installer.
     *
     * @param easyExtensionInstaller the easy extension installer
     */
    public void setEasyExtensionInstaller(EasyExtensionInstaller easyExtensionInstaller) {
        this.easyExtensionInstaller = easyExtensionInstaller;
    }

    /**
     * Sets user service.
     *
     * @param userService the user service
     */
    public void setUserService(UserService userService) {
        this.userService = userService;
    }
}
