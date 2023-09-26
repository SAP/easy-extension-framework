package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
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
public class EasyEventApplicableTasksHandlerIntegrationTest extends ServicelayerTransactionalTest {
    private static final Logger LOG = LoggerFactory.getLogger(EasyEventApplicableTasksHandlerIntegrationTest.class);

    @Resource
    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    @Before
    public void setUp() throws Exception {
        File testRepoDir = new File(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getAbsolutePath() + "/easy-test-repository");
        if (!testRepoDir.exists()) {
            LOG.info("Creation status for repo directory: {}", testRepoDir.createNewFile());
        }
        importCsv("/easycore/test/eventlogdatapopulator/populate/integrationtest/easycore-eventlogdatapopulator-integration-test.impex", "utf-8");
    }

    @Test
    public void getBackofficeNode_Install() {
        List<EasyLocalEventModel> events = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, "000020JD-3"));

        assertNotNull(events);
        assertFalse(events.isEmpty());
        EasyLocalEventModel localEvent = events.get(0);
        assertNotNull(localEvent);

        assertNotNull(localEvent.getApplicableTasks());
        assertFalse(localEvent.getApplicableTasks().isEmpty());
        assertEquals(9, localEvent.getApplicableTasks().size());
    }

    @Test
    public void getAPINode() {
        List<EasyLocalEventModel> events = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, "000020JD-0"));

        assertNotNull(events);
        assertFalse(events.isEmpty());
        EasyLocalEventModel localEvent = events.get(0);
        assertNotNull(localEvent);

        assertNotNull(localEvent.getApplicableTasks());
        assertFalse(localEvent.getApplicableTasks().isEmpty());
        assertEquals(6, localEvent.getApplicableTasks().size());
    }

    @Test
    public void getIntegrationNode() {
        List<EasyLocalEventModel> events = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, "000020JD-1"));

        assertNotNull(events);
        assertFalse(events.isEmpty());
        EasyLocalEventModel localEvent = events.get(0);
        assertNotNull(localEvent);

        assertNotNull(localEvent.getApplicableTasks());
        assertFalse(localEvent.getApplicableTasks().isEmpty());
        assertEquals(6, localEvent.getApplicableTasks().size());

    }

    @Test
    public void getStorefrontNode() {
        List<EasyLocalEventModel> events = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, "000020JD-5"));

        assertNotNull(events);
        assertFalse(events.isEmpty());
        EasyLocalEventModel localEvent = events.get(0);
        assertNotNull(localEvent);

        assertNotNull(localEvent.getApplicableTasks());
        assertFalse(localEvent.getApplicableTasks().isEmpty());
        assertEquals(6, localEvent.getApplicableTasks().size());
    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/eventlogdatapopulator/populate/integrationtest/easycore-eventlogdatapopulator-integration-test-cleanup.impex", "utf-8");
    }
}