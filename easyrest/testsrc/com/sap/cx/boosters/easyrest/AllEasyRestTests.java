package com.sap.cx.boosters.easyrest;

import de.hybris.bootstrap.annotations.IntegrationTest;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;

import com.sap.cx.boosters.easyrest.service.impl.DefaultEasyRestServiceIntegrationTest;
import com.sap.cx.boosters.easyrest.service.impl.EasyRestServiceTest;


@RunWith(Suite.class)
@SuiteClasses({ DefaultEasyRestServiceIntegrationTest.class, EasyRestServiceTest.class })
@IntegrationTest
public class AllEasyRestTests
{
	@BeforeClass
	public static void setUpClass() throws Exception
	{
		TestSetupUtils.loadData();
		TestSetupUtils.startServer();
	}

	@AfterClass
	public static void tearDown()
	{
		TestSetupUtils.stopServer();
		TestSetupUtils.cleanData();
	}

	@Test
	public static void testing()
	{
		//dummy test class
	}
}
