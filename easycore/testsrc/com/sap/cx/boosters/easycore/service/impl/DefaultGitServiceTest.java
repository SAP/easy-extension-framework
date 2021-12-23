/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easycore.service.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;

import java.io.File;
import java.io.IOException;

import org.apache.commons.configuration.Configuration;
import org.apache.commons.io.FileUtils;
import org.apache.log4j.Logger;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.sap.cx.boosters.easycore.constants.EasyCoreConstants.GIT_STATUS;


/**
 *
 */
@UnitTest
public class DefaultGitServiceTest
{
	private static final String GIT_SERVICE_TEST = "git_service_test";
	private static final Logger LOG = Logger.getLogger(DefaultGitServiceTest.class);

	@Mock
	private ConfigurationService configurationService;
	@Mock
	private Configuration configuration;
	private DefaultGitService gitService;

	@Before
	public void setUp() throws Exception
	{
		MockitoAnnotations.initMocks(this);
		when(configurationService.getConfiguration()).thenReturn(configuration);
		when(configuration.getString("easycore.javascript_modules.uri")).thenReturn("https://github.com/eclipse/jgit.git");
		when(configuration.getString("easycore.javascript_modules.branch")).thenReturn(getEmptyTempDir());

		gitService = new DefaultGitService();
		gitService.setConfigurationService(configurationService);
	}

	@Test
	public void testPullRepo() throws Exception
	{
		// given
		final String repoURI = "https://github.com/github/gitignore.git";
		final String repoBranch = "";
		final String path = getEmptyTempDir();

		// when
		final GIT_STATUS status = gitService.pullRepo(repoURI, repoBranch, path);

		// then
		assertEquals(status, GIT_STATUS.DONE);
		assertTrue(new File(getTempDir(), "README.md").exists());
	}

	@Test
	public void testCheckout() throws Exception
	{
		// given
		final String repoURI = "https://github.com/eclipse/jgit.git";
		final String repoBranch = "";
		final String path = getEmptyTempDir();

		// when
		// First time
		gitService.pullRepo(repoURI, repoBranch, path);
		// Second time
		final GIT_STATUS status = gitService.pullRepo(repoURI, repoBranch, path);

		// then
		assertEquals(status, GIT_STATUS.DONE);
		assertTrue(new File(getTempDir(), "README.md").exists());
	}

	@Test
	public void testPullRepoByConfig() throws Exception
	{
		// given
		final String path = getEmptyTempDir();

		// when
		final GIT_STATUS status = gitService.pullRepo(path);

		// then
		assertEquals(status, GIT_STATUS.DONE);
		assertTrue(new File(getTempDir(), "README.md").exists());
	}

	@Test
	public void testPullRepoWithBranch() throws Exception
	{
		// given
		final String repoURI = "https://github.com/eclipse/jgit.git";
		final String repoBranch = "next";
		final String path = getEmptyTempDir();

		// when
		final GIT_STATUS status = gitService.pullRepo(repoURI, repoBranch, path);

		// then
		assertEquals(status, GIT_STATUS.DONE);
		assertTrue(new File(getTempDir(), "README.md").exists());
	}

	@Test
	public void testInvalidURI() throws Exception
	{
		// given
		final String repoURI = "InvalidURI";
		final String repoBranch = "";
		final String path = getEmptyTempDir();

		// when
		final GIT_STATUS status = gitService.pullRepo(repoURI, repoBranch, path);

		// then
		assertEquals(status, GIT_STATUS.INVALID_URI);
	}

	@Test
	public void testAuthenticationRequired() throws Exception
	{
		// given
		final String repoURI = "https://github.com/eclipse/jgit_auth_required.git";
		final String repoBranch = "";
		final String path = getEmptyTempDir();

		// when
		final GIT_STATUS status = gitService.pullRepo(repoURI, repoBranch, path);

		// then
		assertEquals(status, GIT_STATUS.AUTHENTICATION_REQUIRED);
	}

	@Test
	public void testBranchNoFound() throws Exception
	{
		// given
		final String repoURI = "https://github.com/eclipse/jgit.git";
		final String repoBranch = "notfound";
		final String path = getEmptyTempDir();

		// when
		final GIT_STATUS status = gitService.pullRepo(repoURI, repoBranch, path);

		// then
		assertEquals(status, GIT_STATUS.BRANCH_NOT_FOUND);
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
		final File tmpDir = new File(platformTempDir, GIT_SERVICE_TEST);
		return tmpDir;
	}

}