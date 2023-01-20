/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.interceptor;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.LoadInterceptor;
import de.hybris.platform.servicelayer.interceptor.PrepareInterceptor;
import de.hybris.platform.servicelayer.model.ModelContextUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

/**
 * The interceptor for easy extension to update the installed status and installation version
 */
public class EasyExtensionPrepareInterceptor implements PrepareInterceptor<EasyExtensionModel> {

    @Override
    public void onPrepare(EasyExtensionModel extension, InterceptorContext ctx) throws InterceptorException {
        if(ctx.isModified(extension, EasyExtensionModel.INSTALLED) && BooleanUtils.isFalse(extension.getInstalled())){
            extension.setInstalledVersion(null);
        }

        if(ctx.isModified(extension, EasyExtensionModel.INSTALLEDVERSION) && StringUtils.isNotEmpty(extension.getInstalledVersion())){
            extension.setInstalled(Boolean.TRUE);
        }
    }
}
