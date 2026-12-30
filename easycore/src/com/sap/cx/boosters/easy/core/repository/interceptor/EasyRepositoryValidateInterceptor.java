/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.repository.interceptor;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasyRepositoryUnableToConnectInterceptorException;
import com.sap.cx.boosters.easy.core.exception.EasyRepositoryValidationFailedInterceptorException;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.RepositoryLocation;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.ValidateInterceptor;
import java.nio.file.Path;
import org.apache.commons.lang3.StringUtils;


/**
 * This interceptor validates the git repository from remote location on save operation
 */
public class EasyRepositoryValidateInterceptor implements ValidateInterceptor<EasyRepositoryModel> {
    /**
     * The message constant for repository validation failure
     */
    private static final String GIT_REPOSITORY_VALIDATION_FAILED = "Repository (code: %s). validation failed with error [%s]";

    /**
     * The instance of {@link EasyRepositoryService}
     */
    private EasyRepositoryService easyRepositoryService;

    private EasyConfigurationHelper easyConfigurationHelper;

    @Override
    public void onValidate(final EasyRepositoryModel model, final InterceptorContext ctx) throws InterceptorException {
        if (model instanceof EasyLocalRepositoryModel && easyConfigurationHelper.isDeployedOnModelT()) {
            throw new EasyRepositoryValidationFailedInterceptorException("Local repositories are not supported on SAP Commerce Cloud.");
        }
        if (!(model instanceof EasyLocalRepositoryModel) && StringUtils.isNotBlank(model.getLocation())) {
            try {
                RepositoryLocation.resolve(Path.of(easyConfigurationHelper.getRepositoryBaseDirectory()), model.getLocation());
            } catch (final IllegalArgumentException exception) {
                throw new EasyRepositoryValidationFailedInterceptorException(exception.getMessage());
            }
        }
        try {
            final var provider = easyRepositoryService.getRepositoryProvider(model.getItemtype());
            provider.repositoryExists(model);
            model.setValidated(true);
        } catch (final EasyCoreException exception) {
            throw new EasyRepositoryUnableToConnectInterceptorException(String.format(GIT_REPOSITORY_VALIDATION_FAILED, model.getCode(), exception.getMessage()));
        }
    }

    /**
     * Sets easy repository service.
     *
     * @param easyRepositoryService the easy repository service
     */
    public void setEasyRepositoryService(final EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }

    public void setEasyConfigurationHelper(final EasyConfigurationHelper easyConfigurationHelper) {
        this.easyConfigurationHelper = easyConfigurationHelper;
    }
}
