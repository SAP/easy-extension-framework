package com.sap.cx.boosters.easyrest;

import com.sap.cx.boosters.easyrest.service.impl.EasyRestServiceTest;
import com.sap.cx.boosters.easyrest.util.EasyRestImpexGeneratorTest;
import de.hybris.bootstrap.annotations.IntegrationTest;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;

import static org.junit.Assert.assertEquals;


@RunWith(Suite.class)
@SuiteClasses({EasyRestServiceTest.class, EasyRestImpexGeneratorTest.class})
@IntegrationTest
public class AllEasyRestTests {
    @BeforeClass
    public static void setUpClass() throws Exception {
        TestSetupUtils.loadData();
        TestSetupUtils.startServer();
    }

    @AfterClass
    public static void tearDown() {

        TestSetupUtils.stopServer();
    }

    @Test
    public void dummyTest()
    {
        assertEquals("com.sap.cx.boosters.easyrest.AllEasyRestTests", AllEasyRestTests.class.getName());
    }
}
