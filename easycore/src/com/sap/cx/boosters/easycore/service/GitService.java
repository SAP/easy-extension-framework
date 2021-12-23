/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easycore.service;

import com.sap.cx.boosters.easycore.constants.EasyCoreConstants.GIT_STATUS;


public interface GitService
{
	GIT_STATUS pullRepo() throws Exception;

	GIT_STATUS pullRepo(String repoPath) throws Exception;

	GIT_STATUS pullRepo(String repoURI, String repoPath, String branch) throws Exception;

}