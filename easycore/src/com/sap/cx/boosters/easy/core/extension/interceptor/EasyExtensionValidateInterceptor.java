/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.interceptor;

import com.sap.cx.boosters.easy.core.exception.EasyExtensionValidationFailedInterceptorException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.ValidateInterceptor;
import org.apache.commons.lang3.BooleanUtils;

/**
 * Validates constraints on {@link EasyExtensionModel} before persist.
 * Currently enforces: installOnInit=true is only allowed for system repository extensions.
 */
public class EasyExtensionValidateInterceptor implements ValidateInterceptor<EasyExtensionModel> {

    @Override
    public void onValidate(final EasyExtensionModel model, final InterceptorContext ctx) throws InterceptorException {
        if (BooleanUtils.isTrue(model.getInstallOnInit()) && !(model.getRepository() instanceof EasySystemGitRepositoryModel)) {
            throw new EasyExtensionValidationFailedInterceptorException(
                    "installOnInit can be enabled for extensions belonging to a system repository.");
        }
    }
}
