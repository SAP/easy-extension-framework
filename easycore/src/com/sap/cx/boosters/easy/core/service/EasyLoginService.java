/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service;

import java.util.Map;

public interface EasyLoginService
{
	String jwtCreateToken(Map<String, String> claims);

	String jwtAuthentication(String username, String password, Map<String, String> claims);

	boolean jwtValidate(String jwt, Map<String, String> claims);
}
