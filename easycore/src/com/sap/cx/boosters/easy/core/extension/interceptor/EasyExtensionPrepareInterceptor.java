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
import java.util.HashMap;

/**
 * The interceptor for easy extension to update the installed status and installation version
 */
public class EasyExtensionPrepareInterceptor implements PrepareInterceptor<EasyExtensionModel> {

    @Override
    public void onPrepare(final EasyExtensionModel extension, final InterceptorContext ctx) {
        if (!ctx.isNew(extension) && ctx.isModified(extension, EasyExtensionModel.INSTALLED) && BooleanUtils.isFalse(extension.getInstalled())) {
            if (extension.getVersion() != null) {
                extension.setVersion(new EnumMap<>(extension.getVersion()));
                extension.getVersion().remove(ExtensionVersionType.INSTALLED);
            }
            updateLastInstalledRevision(extension);
            if (extension.getRevision() != null) {
                extension.setRevision(new EnumMap<>(extension.getRevision()));
                extension.getRevision().remove(ExtensionVersionType.INSTALLED);
            }
            if (extension.getRelease() != null) {
                extension.setRelease(new HashMap<>(extension.getRelease()));
                extension.getRelease().remove(ExtensionVersionType.INSTALLED);
            }
            if (extension.getEasyVersion() != null) {
                extension.setEasyVersion(new EnumMap<>(extension.getEasyVersion()));
                extension.getEasyVersion().remove(ExtensionVersionType.INSTALLED);
            }
            extension.setCurrentPhase(null);
            extension.setPriority(-1);
        }
        // installed=true is set explicitly by EasyExtensionVersionUpdateTaskProcessor after a successful install.
        // The interceptor no longer derives it implicitly from the REVISION map, which was an action-at-a-distance
        // that could unintentionally mark an extension as installed on any save that wrote a revision containing
        // the INSTALLED key.
    }

    private void updateLastInstalledRevision(final EasyExtensionModel extension) {
        if(MapUtils.isNotEmpty(extension.getRevision()) && extension.getRevision().containsKey(ExtensionVersionType.INSTALLED)){
            extension.setLastInstalledRevision(extension.getRevision().get(ExtensionVersionType.INSTALLED));
        }
    }

}
