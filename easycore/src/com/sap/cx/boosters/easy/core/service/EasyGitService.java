/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;


public interface EasyGitService
{

	GIT_STATUS pullRepo(String repoPath) throws Exception;

	GIT_STATUS pullRepo(String repoURL, String repoPath, String branch) throws Exception;

	String getEasyExtensionsDir();

}