/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.interceptor;

import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.PrepareInterceptor;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.BooleanUtils;

import java.util.EnumMap;

/**
 * The interceptor for easy extension to update the installed status and installation version
 */
public class EasyExtensionPrepareInterceptor implements PrepareInterceptor<EasyExtensionModel> {

    @Override
    public void onPrepare(EasyExtensionModel extension, InterceptorContext ctx) {
        if (ctx.isModified(extension, EasyExtensionModel.INSTALLED) && BooleanUtils.isFalse(extension.getInstalled())) {
            extension.setVersion(new EnumMap<>(extension.getVersion()));
            extension.getVersion().remove(ExtensionVersionType.INSTALLED);
            extension.setHash(new EnumMap<>(extension.getHash()));
            extension.getHash().remove(ExtensionVersionType.INSTALLED);
            updateLastInstalledRevision(extension);
            extension.setRevision(new EnumMap<>(extension.getRevision()));
            extension.getRevision().remove(ExtensionVersionType.INSTALLED);
            extension.setEasyVersion(new EnumMap<>(extension.getEasyVersion()));
            extension.getEasyVersion().remove(ExtensionVersionType.INSTALLED);
            extension.setPriority(-1);
        }

        if (ctx.isModified(extension, EasyExtensionModel.VERSION) && (null != extension.getVersion() && extension.getVersion().containsKey(ExtensionVersionType.INSTALLED))) {
            extension.setInstalled(Boolean.TRUE);
        }

    }

    private void updateLastInstalledRevision(EasyExtensionModel extension) {
        if(MapUtils.isNotEmpty(extension.getRevision()) && extension.getRevision().containsKey(ExtensionVersionType.INSTALLED)){
            extension.setLastInstalledRevision(extension.getRevision().get(ExtensionVersionType.INSTALLED));
        }
    }
}
