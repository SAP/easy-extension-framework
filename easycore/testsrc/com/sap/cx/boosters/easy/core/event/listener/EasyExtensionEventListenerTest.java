/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.testframework.Transactional;
import de.hybris.platform.util.Utilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.Resource;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@IntegrationTest
@Transactional
class EasyExtensionEventListenerTest extends ServicelayerJUnit5BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionEventListenerTest.class);

    private static final String IMPEX_SETUP   = "/easycore/test/event/listener/easycore-easyextensioneventlistener-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/event/listener/easycore-easyextensioneventlistener-integration-test-cleanup.impex";

    @Resource
    private EasyExtensionEventListener easyExtensionEventListener;

    @Resource
    private GenericDao<EasyEventModel> easyEventGenericDao;

    @Resource
    private ImportService importService;

    @BeforeEach
    void setUp() throws Exception {
        File testRepoDir = new File(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getAbsolutePath() + "/easy-test-repository");
        if (!testRepoDir.exists()) {
            LOG.info("Creation status for repo directory: {}", testRepoDir.createNewFile());
        }
        importService.importData(new ClasspathImpExResource(IMPEX_SETUP, "utf-8"));
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
    }

    // -----------------------------------------------------------------------
    // Parameterized: fire event → assert resulting status on the persisted model
    // -----------------------------------------------------------------------

    static Stream<Arguments> onEventCases() {
        return Stream.of(
                arguments("valid repository → SUCCESS",   "000020JC", EasyEventStatusType.SUCCESS),
                arguments("invalid repository → FAILED",  "000020JB", EasyEventStatusType.FAILED)
        );
    }

    @ParameterizedTest(name = "onEvent [{0}]")
    @MethodSource("onEventCases")
    void onEvent_firesEvent_persistsExpectedStatus(
            String description,
            String eventId,
            EasyEventStatusType expectedStatus) {

        EasyExtensionEvent easyExtensionEvent = new EasyExtensionEvent();
        easyExtensionEvent.setEventId(eventId);
        easyExtensionEvent.setLocalNodeOnly(true);

        easyExtensionEventListener.onEvent(easyExtensionEvent);

        EasyEventModel easyEvent = getEvent(eventId);
        assertEquals(expectedStatus, easyEvent.getStatus(),
                () -> "Expected status " + expectedStatus + " for event " + eventId);
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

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