/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.domain.interceptors;

import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.ValidateInterceptor;

import java.io.IOException;

import org.eclipse.jgit.api.errors.GitAPIException;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;


/**
 *
 */
public class RepositoryValidateInterceptor implements ValidateInterceptor<RepositoryModel>
{
	private static final String GIT_REPOSITORY_VALIDATION_FAILED = "GIT repository (code: %s). validation failed with error %s";
	private final EasyGitService easyGitService;

	public RepositoryValidateInterceptor(final EasyGitService easyGitService)
	{
		this.easyGitService = easyGitService;
	}

	@Override
	public void onValidate(final RepositoryModel model, final InterceptorContext ctx) throws InterceptorException
	{
		try
		{
			final GIT_STATUS result = easyGitService.validate(model.getURL(), model.getBranch(), model.getLogin(),
					model.getSecret());
			if (!GIT_STATUS.DONE.equals(result))
			{
				throw new InterceptorException(
						String.format(GIT_REPOSITORY_VALIDATION_FAILED, model.getCode(), result));
			}
		}
		catch (IOException | GitAPIException e)
		{
			throw new InterceptorException(String.format(GIT_REPOSITORY_VALIDATION_FAILED, model.getCode(), e.getMessage()), e);
		}
	}

}
