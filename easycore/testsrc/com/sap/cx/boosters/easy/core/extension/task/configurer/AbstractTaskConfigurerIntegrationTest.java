package com.sap.cx.boosters.easy.core.extension.task.configurer;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;

/**
 * Shared base class for {@link EasyExtensionTaskConfigurer} integration tests.
 * <p>
 * Provides {@link #buildLocalEvent} and {@link #buildGlobalEvent} factory helpers
 * so that each concrete test class only declares its own {@code @Resource} bean and
 * scenario data — no boilerplate duplication.
 * </p>
 */
abstract class AbstractTaskConfigurerIntegrationTest extends ServicelayerJUnit5BaseTest {

    /** Default global event code used across all configurer tests. */
    protected static final String GLOBAL_EVENT_CODE = "T00001";

    /**
     * Builds a {@link EasyLocalEventModel} wired to a matching global event.
     *
     * @param code      the local-event code (e.g. {@code "T00001-0"})
     * @param nodeType  the node-group type (may be {@code null})
     * @param eventType the global event type
     * @param startup   whether the global event is a startup event
     */
    protected EasyLocalEventModel buildLocalEvent(final String code,
                                                  final String nodeType,
                                                  final EasyEventTypeEnum eventType,
                                                  final boolean startup) {
        final EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode(code);
        localEvent.setNodeType(nodeType);
        localEvent.setGlobalEvent(buildGlobalEvent(eventType, startup));
        return localEvent;
    }

    /**
     * Builds a minimal {@link EasyEventModel} with a fixed code, the given type and startup flag.
     */
    protected EasyEventModel buildGlobalEvent(final EasyEventTypeEnum type, final boolean startup) {
        final EasyEventModel event = new EasyEventModel();
        event.setCode(GLOBAL_EVENT_CODE);
        event.setType(type);
        event.setStartup(startup);
        return event;
    }
}

