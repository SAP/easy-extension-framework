/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.exception;

import de.hybris.platform.servicelayer.interceptor.InterceptorException;


public class EasyCronJobValidationFailedInterceptorException extends InterceptorException
{

	public EasyCronJobValidationFailedInterceptorException(final String message)
	{
		super(message);
	}

	public EasyCronJobValidationFailedInterceptorException(final String message, final Throwable cause)
	{
		super(message, cause);
	}

}
