/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;


public interface EasyGitService
{

	GIT_STATUS pullRepo(String destFolder, String secret) throws Exception;

	GIT_STATUS pullRepo(String repoURL, String repoBranch, String destFolder, String userId, String secret, Boolean creds)
			throws Exception;

	String getEasyExtensionsDir();
}