/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.interceptor;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasySystemItemLockedInterceptorException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.RemoveInterceptor;

/**
 * Prevents deletion of an {@link EasyExtensionModel} that belongs to an {@link EasySystemGitRepositoryModel} while system
 * item locking is enabled. Uninstall (which does not delete the model) is guarded separately in the installer.
 */
public class EasyExtensionRemoveInterceptor implements RemoveInterceptor<EasyExtensionModel> {

    private ConfigurationService configurationService;

    @Override
    public void onRemove(final EasyExtensionModel extension, final InterceptorContext interceptorContext) throws InterceptorException {
        if (extension.getRepository() instanceof EasySystemGitRepositoryModel && isSystemLockingEnabled()) {
            throw new EasySystemItemLockedInterceptorException(String.format(
                    "System extension '%s' cannot be removed while system item locking is enabled.", extension.getId()));
        }
    }

    private boolean isSystemLockingEnabled() {
        return configurationService.getConfiguration()
                .getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true);
    }

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}
