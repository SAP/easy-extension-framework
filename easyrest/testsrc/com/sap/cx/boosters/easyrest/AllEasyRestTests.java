package com.sap.cx.boosters.easyrest;

import com.sap.cx.boosters.easyrest.jalo.EasyRestTest;
import com.sap.cx.boosters.easyrest.service.impl.EasyRestServiceIntegrationTest;
import com.sap.cx.boosters.easyrest.service.impl.EasyRestServiceTest;
import com.sap.cx.boosters.easyrest.util.EasyRestImpexGeneratorTest;
import de.hybris.bootstrap.annotations.IntegrationTest;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;


@RunWith(Suite.class)
@SuiteClasses({EasyRestServiceTest.class, EasyRestServiceIntegrationTest.class, EasyRestImpexGeneratorTest.class})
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
    public static void testing()
    {
        //dummy test class
    }
}
