/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.services;

import com.hybris.cockpitng.core.config.CockpitConfigurationException;
import com.hybris.cockpitng.core.config.impl.jaxb.Config;
import org.springframework.beans.factory.InitializingBean;

/**
 * The interface Backoffice config update service.
 */
public interface BackofficeConfigUpdateService {

    /**
     * Parse configuration config.
     *
     * @param configString the config string
     *
     * @return the config
     */
    Config parseConfiguration(String configString);

    /**
     * Update configuration boolean.
     *
     * @param configString the config string
     *
     * @return the boolean
     *
     * @throws CockpitConfigurationException the cockpit configuration exception
     */
    boolean updateConfiguration(String configString) throws CockpitConfigurationException;

    /**
     * Applies the configuration file of an extension. It replaces what the same file has added before. The entries of
     * other extensions stay, also for the same context.
     *
     * @param extensionId  the id of the extension
     * @param fileName     the name of the configuration file
     * @param configString the content of the configuration file
     * @return whether the configuration has changed
     * @throws CockpitConfigurationException if the configuration can't be read or stored
     */
    boolean updateConfiguration(String extensionId, String fileName, String configString) throws CockpitConfigurationException;
}
