/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.listener;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;
import java.util.Optional;


/**
 * The type Easy ext redeploy listener.
 */
public class EasyExtRedeployListener extends AbstractEventListener<EasyExtensionUpdateEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
    private static final String EASY_EXTENSIONS_REPO_BRANCH = "easy.extensions_repo.branch";
    private static final String EASY_EXTENSIONS_REPO_URL = "easy.extensions_repo.url";
    private static final String CLUSTER_ID = "cluster.id";

    private final ConfigurationService configurationService;
    private final EasyExtensionService easyExtensionService;

    private final UserService userService;


    /**
     * Instantiates a new Easy ext redeploy listener.
     *
     * @param configurationService the configuration service
     * @param extensionService     the extension service
     * @param userService          the user service
     */
    public EasyExtRedeployListener(final ConfigurationService configurationService, final EasyExtensionService extensionService, final UserService userService) {
        this.configurationService = configurationService;
        this.easyExtensionService = extensionService;
        this.userService = userService;
    }


    /**
     * This method is called by and processes the given event.
     *
     * @param event the event to be processed
     */
    @Override
    protected void onEvent(final EasyExtensionUpdateEvent event) {
        if (null != event.getEventOwner()) {
            userService.setCurrentUser(userService.getUserForUID(event.getEventOwner()));
        }

        final var c = getConfigurationService().getConfiguration();
        if (event.getClusterId().equals(c.getProperty(CLUSTER_ID))) {
            //For the same node id, no action required.
            return;
        }

        if (UpdateEventType.CONFIG_UPDATE == event.getEventType() && StringUtils.isNotBlank(event.getRepoURL())
                && StringUtils.isNotBlank(event.getRepoBranch())) {
            // Update the configuration.
            LOG.debug("Executing redeploy for updated Config params Repo :{} Branch : {} ", event.getRepoURL(),
                    event.getRepoBranch());
            c.setProperty(EASY_EXTENSIONS_REPO_BRANCH, event.getRepoBranch());
            c.setProperty(EASY_EXTENSIONS_REPO_URL, event.getRepoURL());
            c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID,
                    Optional.ofNullable(event.getUserId()).orElse(StringUtils.EMPTY));
            LOG.info("GIT credentials have been stored in memory and broadcaster.");
            c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET,
                    Optional.ofNullable(event.getPassword()).orElse(StringUtils.EMPTY));
        }

        try {
            final String secret = event.getPassword();
            if (event.getEventType() == UpdateEventType.CONFIG_UPDATE
                    || event.getEventType() == UpdateEventType.REDEPLOYEXTENSIONS) {
                getEasyExtensionService().reloadEasyExtensions(secret, event.getGlobalDeploymentId());
            }
        } catch (final EasyCoreException ex) {
            LOG.error(" Easy Extension Reload from Repo failed!", ex);
        }
    }


    /**
     * Gets configuration service.
     *
     * @return the configurationService
     */
    public ConfigurationService getConfigurationService() {
        return configurationService;
    }


    /**
     * Gets easy extension service.
     *
     * @return the easyExtensionService
     */
    public EasyExtensionService getEasyExtensionService() {
        return easyExtensionService;
    }


    /**
     * Gets user service.
     *
     * @return the user service
     */
    public UserService getUserService() {
        return userService;
    }

}
