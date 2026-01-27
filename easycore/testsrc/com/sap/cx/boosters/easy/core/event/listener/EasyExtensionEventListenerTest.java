/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.util.Utilities;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.Resource;
import java.io.File;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

@IntegrationTest
public class EasyExtensionEventListenerTest extends ServicelayerTransactionalTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionEventListenerTest.class);

    @Resource
    private EasyExtensionEventListener easyExtensionEventListener;

    @Resource
    private GenericDao<EasyEventModel> easyEventGenericDao;

    @Before
    public void setUp() throws Exception {
        File testRepoDir = new File(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getAbsolutePath() + "/easy-test-repository");
        if (!testRepoDir.exists()) {
            LOG.info("Creation status for repo directory: {}", testRepoDir.createNewFile());
        }
        importCsv("/easycore/test/event/listener/easycore-easyextensioneventlistener-integration-test.impex", "utf-8");
    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/event/listener/easycore-easyextensioneventlistener-integration-test-cleanup.impex", "utf-8");
    }

    @Test
    public void onEvent() {
        String eventId = "000020JC";
        EasyExtensionEvent easyExtensionEvent = new EasyExtensionEvent();
        easyExtensionEvent.setEventId(eventId);
        easyExtensionEvent.setLocalNodeOnly(true);
        easyExtensionEventListener.onEvent(easyExtensionEvent);
        EasyEventModel easyEvent = getEvent(eventId);
        assertEquals(EasyEventStatusType.SUCCESS, easyEvent.getStatus());
    }

    @Test
    public void onEventInvalidRepository() {
        String eventId = "000020JB";
        EasyExtensionEvent easyExtensionEvent = new EasyExtensionEvent();
        easyExtensionEvent.setEventId(eventId);
        easyExtensionEvent.setLocalNodeOnly(true);
        easyExtensionEventListener.onEvent(easyExtensionEvent);
        EasyEventModel easyEvent = getEvent(eventId);
        assertEquals(EasyEventStatusType.FAILED, easyEvent.getStatus());
    }

    private EasyEventModel getEvent(String eventId) {
        List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, eventId));
        assertNotNull(events);
        assertFalse(events.isEmpty());
        assertEquals(1, events.size());
        EasyEventModel easyEvent = events.getFirst();
        assertNotNull(easyEvent);
        return easyEvent;
    }

}