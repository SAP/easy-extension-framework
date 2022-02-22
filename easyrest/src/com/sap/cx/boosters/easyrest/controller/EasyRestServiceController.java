/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.controller;

import java.util.Map;


public interface EasyRestServiceController
{
	Map<String, Object> execute(Map<String, Object> ctx);
}
