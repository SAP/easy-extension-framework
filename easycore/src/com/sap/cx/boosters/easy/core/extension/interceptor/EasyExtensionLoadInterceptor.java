/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.interceptor;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.LoadInterceptor;
import org.apache.commons.lang3.StringUtils;

/**
 * The load interceptor to use the default icon for the easy extension if an icon is not configured.
 */
public class EasyExtensionLoadInterceptor implements LoadInterceptor<EasyExtensionModel> {

    @Override
    public void onLoad(EasyExtensionModel extension, InterceptorContext ctx) throws InterceptorException {
        if (StringUtils.isBlank(extension.getIcon())) {
            extension.setIcon("/static/img/easy.png");
        }
    }
}
