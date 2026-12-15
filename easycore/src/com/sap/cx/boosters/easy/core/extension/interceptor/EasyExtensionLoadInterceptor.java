/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.interceptor;

import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.LoadInterceptor;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;

/**
 * The load interceptor to use the default icon for the easy extension if an icon is not configured.
 */
public class EasyExtensionLoadInterceptor implements LoadInterceptor<EasyExtensionModel> {

    private static final String HAC_WEBROOT = "hac.webroot";

    private static final String STATIC_IMG_EASY_PNG = "/static/img/easy.png";

    private ConfigurationService configurationService;

    @Override
    public void onLoad(final EasyExtensionModel extension, final InterceptorContext ctx) throws InterceptorException {
        if (StringUtils.isBlank(extension.getIcon())) {
            extension.setIcon(String.format("%s%s", configurationService.getConfiguration().getString(HAC_WEBROOT, StringUtils.EMPTY), STATIC_IMG_EASY_PNG));
        }
        if(null==extension.getLastInstalledRevision() && MapUtils.isNotEmpty(extension.getRevision()) && extension.getRevision().containsKey(ExtensionVersionType.INSTALLED)){
            extension.setLastInstalledRevision(extension.getRevision().get(ExtensionVersionType.INSTALLED));
        }
    }

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}
