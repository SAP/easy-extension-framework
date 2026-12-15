/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.event;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.event.PublishEventContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EasyClearComposedTypeEvent}.
 * <p>
 * Verifies the {@code canPublish} logic for all combinations of:
 * <ul>
 *   <li>{@code localNodeOnly = true} vs. {@code localNodeOnly = false}</li>
 *   <li>source node == target node (same cluster node) vs. source != target</li>
 *   <li>null {@link PublishEventContext}</li>
 * </ul>
 * </p>
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
public class EasyClearComposedTypeEventTest {

    private static final int NODE_1 = 1;
    private static final int NODE_2 = 2;
    private static final int NODE_3 = 3;
    private static final String TEST_TYPE_CODE = "TestType";

    @InjectMocks
    private EasyClearComposedTypeEvent event;

    @Test
    void newEvent_shouldHaveLocalNodeOnlyTrue() {
        assertTrue(event.isLocalNodeOnly(), "Default localNodeOnly should be true");
    }

    @Test
    void setTypeCode_shouldReturnCorrectValue() {
        event.setTypeCode(TEST_TYPE_CODE);
        assertEquals(TEST_TYPE_CODE, event.getTypeCode());
    }

    @Test
    void setLocalNodeOnly_false_shouldReturnFalse() {
        event.setLocalNodeOnly(false);
        assertFalse(event.isLocalNodeOnly());
    }

    @Test
    void getTypeCode_whenNotSet_shouldReturnNull() {
        assertNull(event.getTypeCode());
    }

    @Test
    void canPublish_nullContext_localNodeOnly_shouldReturnTrue() {
        event.setLocalNodeOnly(true);
        assertTrue(event.canPublish(null), "null context should always return true (local)");
    }

    @Test
    void canPublish_nullContext_notLocalNodeOnly_shouldReturnTrue() {
        event.setLocalNodeOnly(false);
        assertTrue(event.canPublish(null), "null context should always return true (cluster)");
    }

    @Test
    void canPublish_localNodeOnly_sameNode_shouldReturnTrue() {
        event.setLocalNodeOnly(true);
        PublishEventContext ctx = mockContext(NODE_1, NODE_1);
        assertTrue(event.canPublish(ctx), "localNodeOnly=true should publish when source==target");
    }

    @Test
    void canPublish_localNodeOnly_differentNode_shouldReturnFalse() {
        event.setLocalNodeOnly(true);
        PublishEventContext ctx = mockContext(NODE_1, NODE_2);
        assertFalse(event.canPublish(ctx), "localNodeOnly=true should NOT publish when source!=target");
    }

    @Test
    void canPublish_notLocalNodeOnly_sameNode_shouldReturnFalse() {
        event.setLocalNodeOnly(false);
        PublishEventContext ctx = mockContext(NODE_1, NODE_1);
        assertFalse(event.canPublish(ctx), "localNodeOnly=false should NOT publish when source==target");
    }

    @Test
    void canPublish_notLocalNodeOnly_differentNode_shouldReturnTrue() {
        event.setLocalNodeOnly(false);
        PublishEventContext ctx = mockContext(NODE_3, NODE_2);
        assertTrue(event.canPublish(ctx), "localNodeOnly=false should publish when source!=target");
    }

    /**
     * Provides: localNodeOnly, sourceNodeId, targetNodeId, expectedResult, description
     */
    static Stream<Arguments> canPublishCombinations() {
        return Stream.of(
                // null context always returns true regardless of localNodeOnly
                Arguments.of(true, 0, 0, true, "localNodeOnly=true,  null ctx → true"),
                // localNodeOnly=true: only same-node publishes
                Arguments.of(true, NODE_1, NODE_1, true, "localNodeOnly=true,  same node → true"),
                Arguments.of(true, NODE_1, NODE_2, false, "localNodeOnly=true,  diff node → false"),
                Arguments.of(true, NODE_2, NODE_3, false, "localNodeOnly=true,  diff node → false"),
                // localNodeOnly=false: only different-node publishes
                Arguments.of(false, NODE_1, NODE_1, false, "localNodeOnly=false, same node → false"),
                Arguments.of(false, NODE_1, NODE_2, true, "localNodeOnly=false, diff node → true"),
                Arguments.of(false, NODE_3, NODE_2, true, "localNodeOnly=false, diff node → true")
        );
    }

    @ParameterizedTest(name = "{4}")
    @MethodSource("canPublishCombinations")
    void canPublish_parameterized(boolean localNodeOnly, int sourceNode, int targetNode,
                                  boolean expectedResult, String description) {
        event.setLocalNodeOnly(localNodeOnly);
        PublishEventContext ctx = (sourceNode == 0 && targetNode == 0) ? null : mockContext(sourceNode, targetNode);
        assertEquals(expectedResult, event.canPublish(ctx), description);
    }

    private static PublishEventContext mockContext(int sourceNodeId, int targetNodeId) {
        PublishEventContext ctx = mock(PublishEventContext.class);
        when(ctx.getSourceNodeId()).thenReturn(sourceNodeId);
        when(ctx.getTargetNodeId()).thenReturn(targetNodeId);
        return ctx;
    }
}
