package com.sap.cx.boosters.easy.core.event.logger.converter;

import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.util.Utilities;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Resource;
import java.io.File;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

@IntegrationTest
public class EventLogDataPopulatorIntegrationTest extends ServicelayerTransactionalTest {

    private static final Logger LOG = LoggerFactory.getLogger(EventLogDataPopulatorIntegrationTest.class);

    @Resource
    private Converter<EasyEventModel, EasyEventLogData> eventLogDataConverter;

    @Resource
    private GenericDao<EasyEventModel> easyEventGenericDao;

    @Before
    public void setUp() throws Exception {
        File testRepoDir = new File(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getAbsolutePath() + "/easy-test-repository");
        if (!testRepoDir.exists()) {
            LOG.info("Creation status for repo directory: {}", testRepoDir.createNewFile());
        }
        importCsv("/easycore/test/eventlogdatapopulator/populate/integrationtest/easycore-eventlogdatapopulator-integration-test.impex", "utf-8");
    }

    @Test
    public void testEvent() {
        List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, "000020JD"));

        assertNotNull(events);
        assertFalse(events.isEmpty());

        EasyEventLogData easyEventLogData = eventLogDataConverter.convert(events.get(0));

        assertNotNull(easyEventLogData);
        assertEquals(100, easyEventLogData.getProgressPercentage());

    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/eventlogdatapopulator/populate/integrationtest/easycore-eventlogdatapopulator-integration-test-cleanup.impex", "utf-8");
    }

}