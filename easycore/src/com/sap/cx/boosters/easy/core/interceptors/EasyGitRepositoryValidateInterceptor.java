/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.interceptors;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.ValidateInterceptor;


/**
 * The type Repository validate interceptor.
 */
public class EasyGitRepositoryValidateInterceptor implements ValidateInterceptor<EasyGitRepositoryModel> {
    private static final String GIT_REPOSITORY_VALIDATION_FAILED = "GIT repository (code: %s). validation failed with error %s";
    private final EasyGitService easyGitService;

    /**
     * Instantiates a new Repository validate interceptor.
     *
     * @param easyGitService the easy git service
     */
    public EasyGitRepositoryValidateInterceptor(final EasyGitService easyGitService) {
        this.easyGitService = easyGitService;
    }

    @Override
    public void onValidate(final EasyGitRepositoryModel model, final InterceptorContext ctx) throws InterceptorException {
        try {
            final GIT_STATUS result = easyGitService.validate(model.getUrl(), model.getBranch(), model.getLogin(),
                    model.getSecret());
            if (!GIT_STATUS.DONE.equals(result)) {
                throw new InterceptorException(
                        String.format(GIT_REPOSITORY_VALIDATION_FAILED, model.getCode(), result));
            }
        } catch (EasyCoreException e) {
            throw new InterceptorException(String.format(GIT_REPOSITORY_VALIDATION_FAILED, model.getCode(), e.getMessage()), e);
        }
    }

}
