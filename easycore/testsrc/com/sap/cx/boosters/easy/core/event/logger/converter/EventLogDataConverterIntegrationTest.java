package com.sap.cx.boosters.easy.core.event.logger.converter;

import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import org.junit.After;
import org.junit.Test;

import jakarta.annotation.Resource;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@IntegrationTest
public class EventLogDataConverterIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private Converter<EasyEventModel, EasyEventLogData> eventLogDataConverter;

    @Resource
    private EasyEventService easyEventService;


    @Test
    public void testConvert() throws Exception {
        importCsv("/easycore/test/eventlogdatapopulator/populate/integrationtest/success/easycore-eventlogdatapopulator-integration-test.impex", "utf-8");
        EasyEventModel event = easyEventService.getEventForCode("000020JD");
        assertNotNull(event);

        EasyEventLogData easyEventLogData = eventLogDataConverter.convert(event);

        assertNotNull(easyEventLogData);
        assertEquals(100, easyEventLogData.getProgressPercentage());

    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/eventlogdatapopulator/populate/integrationtest/success/easycore-eventlogdatapopulator-integration-test-cleanup.impex", "utf-8");
    }

}