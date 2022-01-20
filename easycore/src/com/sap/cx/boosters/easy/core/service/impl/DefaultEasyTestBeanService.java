/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.service.EasyTestBeanService;

/**
 *
 */
public class DefaultEasyTestBeanService implements EasyTestBeanService
{

	public String sayHello(final String name)
	{
		return "Hello " + name;
	}
}
