/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;
import org.apache.commons.configuration.Configuration;
import org.apache.commons.io.FileUtils;
import org.apache.log4j.Logger;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import java.io.File;
import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;


/**
 *
 */
@UnitTest
public class DefaultEasyGitServiceTest
{
	private static final String GIT_TEMP_DIR = "git_service_test";
	private static final Logger LOG = Logger.getLogger(DefaultEasyGitServiceTest.class);

	@Mock
	private ConfigurationService configurationService;
	@Mock
	private Configuration configuration;
	private DefaultEasyGitService easyGitService;

	final String userId = "";
	final String secret = "";

	@Before
	public void setUp() throws Exception
	{
		MockitoAnnotations.initMocks(this);
		when(configurationService.getConfiguration()).thenReturn(configuration);
		when(configuration.getString("easy.extensions_repo.url"))
				.thenReturn("https://github.com/YannickRobin/easy_extensions_demo.git");
		when(configuration.getString("easy.extensions_repo.branch")).thenReturn("");

		easyGitService = new DefaultEasyGitService();
		easyGitService.setConfigurationService(configurationService);
	}

	@Test
	public void testPullRepo() throws Exception
	{
		// given
		final String repoURL = "https://github.com/YannickRobin/easy_extensions_demo.git";
		final String repoBranch = "";
		final String path = getEmptyTempDir();

		// when
		final GIT_STATUS status = easyGitService.pullRepo(repoURL, repoBranch, path, userId, secret);

		// then
		assertEquals(GIT_STATUS.DONE, status);
		assertTrue(new File(getTempDir(), "README.md").exists());
	}

	@Test
	public void testCheckout() throws Exception
	{
		// given
		final String repoURL = "https://github.com/YannickRobin/easy_extensions_demo.git";
		final String repoBranch = "";
		final String path = getEmptyTempDir();

		// when
		// First time
		easyGitService.pullRepo(repoURL, repoBranch, path, userId, secret);
		// Second time
		final GIT_STATUS status = easyGitService.pullRepo(repoURL, repoBranch, path, userId, secret);

		// then
		assertEquals(GIT_STATUS.DONE, status);
		assertTrue(new File(getTempDir(), "README.md").exists());
	}

	@Test
	public void testPullRepoByConfig() throws Exception
	{
		// given
		final String path = getEmptyTempDir();
		final String repoURL = "https://github.com/YannickRobin/easy_extensions_demo.git";
		final String repoBranch = "test";
		final String code = "id";
		final String name = "name";
		final RepositoryModel repo = new RepositoryModel(repoURL, repoBranch, code, userId, name, null, secret);
		repo.setLocation(path);
		repo.setValidated(Boolean.TRUE);

		// when
		final GIT_STATUS status = easyGitService.pullRepo(repo);

		// then
		assertEquals(GIT_STATUS.DONE, status);
		assertTrue(new File(getTempDir(), "README.md").exists());
	}

	@Test
	public void testPullRepoWithBranch() throws Exception
	{
		// given
		final String repoURL = "https://github.com/YannickRobin/easy_extensions_demo.git";
		final String repoBranch = "test";
		final String path = getEmptyTempDir();

		// when
		final GIT_STATUS status = easyGitService.pullRepo(repoURL, repoBranch, path, userId, secret);

		// then
		assertEquals(GIT_STATUS.DONE, status);
		assertTrue(new File(getTempDir(), "README.md").exists());
	}

	@Test
	public void testInvalidURI() throws Exception
	{
		// given
		final String repoURL = "InvalidURL";
		final String repoBranch = "";
		final String path = getEmptyTempDir();

		// when
		final GIT_STATUS status = easyGitService.pullRepo(repoURL, repoBranch, path, userId, secret);

		// then
		assertEquals(GIT_STATUS.INVALID_URL, status);
	}

	@Test
	public void testAuthenticationRequired() throws Exception
	{
		// given
		final String repoURL = "https://github.com/eclipse/jgit_auth_required.git";
		final String repoBranch = "";
		final String path = getEmptyTempDir();

		// when
		final GIT_STATUS status = easyGitService.pullRepo(repoURL, repoBranch, path, userId, secret);

		// then
		assertEquals(GIT_STATUS.AUTHENTICATION_REQUIRED, status);
	}

	@Test
	public void testBranchNoFound() throws Exception
	{
		// given
		final String repoURL = "https://github.com/YannickRobin/easy_extensions_demo.git";
		final String repoBranch = "notfound";
		final String path = getEmptyTempDir();

		// when
		final GIT_STATUS status = easyGitService.pullRepo(repoURL, repoBranch, path, userId, secret);

		// then
		assertEquals(GIT_STATUS.BRANCH_NOT_FOUND, status);
	}

	private String getEmptyTempDir()
	{
		final File tmpDir = getTempDir();

		try
		{
			FileUtils.deleteDirectory(tmpDir);
		}
		catch (final IOException e)
		{
			e.printStackTrace();
		}

		return tmpDir.getAbsolutePath();
	}

	private File getTempDir()
	{
		final String platformTempDir = Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath();
		final File tmpDir = new File(platformTempDir, GIT_TEMP_DIR);
		return tmpDir;
	}

}