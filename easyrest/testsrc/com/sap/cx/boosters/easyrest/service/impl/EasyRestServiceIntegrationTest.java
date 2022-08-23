/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.service.impl;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import org.junit.Before;
import org.junit.Test;

import javax.annotation.Resource;

import static org.junit.Assert.assertTrue;

@IntegrationTest
public class EasyRestServiceIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyRestService easyRestService;

    private String script;

    private EasyRestContext context;

    @Before
    public void setUp() {
        EasyRestModel easyRest = new EasyRestModel();
        context = new EasyRestContext();
        context.setEasyRest(easyRest);
        script = "response.'body' = 'hello EasyRestServiceUnitTest';  return response";
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testExecuteByScript_Disabled() {
        ((DefaultEasyRestService) easyRestService).setExecuteByScriptEnabled(false);
        easyRestService.executeByScript(script, context);
    }

    @Test
    public void testExecuteByScript_Enabled() {
        ((DefaultEasyRestService) easyRestService).setExecuteByScriptEnabled(true);
        EasyRestResponse response = easyRestService.executeByScript(script, context);
        assertTrue(response.getResponseCode() == 200);
    }

}
