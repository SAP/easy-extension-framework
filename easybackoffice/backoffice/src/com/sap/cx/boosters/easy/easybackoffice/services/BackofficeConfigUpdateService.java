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
}
