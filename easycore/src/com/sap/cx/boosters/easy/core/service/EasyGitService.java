/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;


public interface EasyGitService
{

	GIT_STATUS pullRepo(String destFolder) throws Exception;

	GIT_STATUS pullRepo(String repoURL, final String repoBranch, final String path) throws Exception;

	String getEasyExtensionsDir();

}