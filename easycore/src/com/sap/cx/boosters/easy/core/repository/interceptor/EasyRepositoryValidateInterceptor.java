/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.repository.interceptor;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasyRepositoryUnableToConnectInterceptorException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.ValidateInterceptor;


/**
 * This interceptor validates the git repository from remote location on save operation
 */
public class EasyRepositoryValidateInterceptor implements ValidateInterceptor<EasyRepositoryModel> {
    /**
     * The message constant for repository validation failure
     */
    private static final String GIT_REPOSITORY_VALIDATION_FAILED = "GIT repository (code: %s). validation failed with error [%s]";

    /**
     * The instance of {@link EasyRepositoryService}
     */
    private EasyRepositoryService easyRepositoryService;

    @Override
    public void onValidate(final EasyRepositoryModel model, final InterceptorContext ctx) throws InterceptorException {
        try {
            var provider = easyRepositoryService.getRepositoryProvider(model.getItemtype());
            provider.validateRepository(model);
            model.setValidated(true);
        } catch (EasyCoreException e) {
            throw new EasyRepositoryUnableToConnectInterceptorException(String.format(GIT_REPOSITORY_VALIDATION_FAILED, model.getCode(), e.getMessage()));
        }
    }

    /**
     * Sets easy repository service.
     *
     * @param easyRepositoryService the easy repository service
     */
    public void setEasyRepositoryService(EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }
}
