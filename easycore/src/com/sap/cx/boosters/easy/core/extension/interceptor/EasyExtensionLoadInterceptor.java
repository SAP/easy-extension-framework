/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.interceptor;

import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.LoadInterceptor;
import org.apache.commons.collections4.MapUtils;

/**
 * The load interceptor for the easy extension.
 */
public class EasyExtensionLoadInterceptor implements LoadInterceptor<EasyExtensionModel> {

    @Override
    public void onLoad(final EasyExtensionModel extension, final InterceptorContext ctx) throws InterceptorException {
        if (null == extension.getLastInstalledRevision() && MapUtils.isNotEmpty(extension.getRevision()) && extension.getRevision().containsKey(ExtensionVersionType.INSTALLED)) {
            extension.setLastInstalledRevision(extension.getRevision().get(ExtensionVersionType.INSTALLED));
        }
    }
}
