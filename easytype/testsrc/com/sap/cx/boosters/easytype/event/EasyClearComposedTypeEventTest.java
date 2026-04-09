/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.event;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.event.PublishEventContext;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;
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
@RunWith(MockitoJUnitRunner.class)
public class EasyClearComposedTypeEventTest {

    private static final int NODE_1 = 1;
    private static final int NODE_2 = 2;
    private static final int NODE_3 = 3;
    private static final String TEST_TYPE_CODE = "TestType";

    private EasyClearComposedTypeEvent event;

    @Before
    public void setUp() {
        event = new EasyClearComposedTypeEvent();
    }

    // -----------------------------------------------------------------------
    // Construction & property accessors
    // -----------------------------------------------------------------------

    @Test
    public void newEvent_shouldHaveLocalNodeOnlyTrue() {
        assertTrue("Default localNodeOnly should be true", event.isLocalNodeOnly());
    }

    @Test
    public void setTypeCode_shouldReturnCorrectValue() {
        event.setTypeCode(TEST_TYPE_CODE);
        assertEquals(TEST_TYPE_CODE, event.getTypeCode());
    }

    @Test
    public void setLocalNodeOnly_false_shouldReturnFalse() {
        event.setLocalNodeOnly(false);
        assertFalse(event.isLocalNodeOnly());
    }

    @Test
    public void getTypeCode_whenNotSet_shouldReturnNull() {
        assertNull(event.getTypeCode());
    }

    // -----------------------------------------------------------------------
    // canPublish — null context (always publishable)
    // -----------------------------------------------------------------------

    @Test
    public void canPublish_nullContext_localNodeOnly_shouldReturnTrue() {
        event.setLocalNodeOnly(true);
        assertTrue("null context should always return true (local)", event.canPublish(null));
    }

    @Test
    public void canPublish_nullContext_notLocalNodeOnly_shouldReturnTrue() {
        event.setLocalNodeOnly(false);
        assertTrue("null context should always return true (cluster)", event.canPublish(null));
    }

    // -----------------------------------------------------------------------
    // canPublish — localNodeOnly = true (publish only on SAME node)
    // -----------------------------------------------------------------------

    @Test
    public void canPublish_localNodeOnly_sameNode_shouldReturnTrue() {
        event.setLocalNodeOnly(true);
        PublishEventContext ctx = mockContext(NODE_1, NODE_1);
        assertTrue("localNodeOnly=true should publish when source==target", event.canPublish(ctx));
    }

    @Test
    public void canPublish_localNodeOnly_differentNode_shouldReturnFalse() {
        event.setLocalNodeOnly(true);
        PublishEventContext ctx = mockContext(NODE_1, NODE_2);
        assertFalse("localNodeOnly=true should NOT publish when source!=target", event.canPublish(ctx));
    }

    // -----------------------------------------------------------------------
    // canPublish — localNodeOnly = false (publish only on DIFFERENT nodes)
    // -----------------------------------------------------------------------

    @Test
    public void canPublish_notLocalNodeOnly_sameNode_shouldReturnFalse() {
        event.setLocalNodeOnly(false);
        PublishEventContext ctx = mockContext(NODE_1, NODE_1);
        assertFalse("localNodeOnly=false should NOT publish when source==target", event.canPublish(ctx));
    }

    @Test
    public void canPublish_notLocalNodeOnly_differentNode_shouldReturnTrue() {
        event.setLocalNodeOnly(false);
        PublishEventContext ctx = mockContext(NODE_3, NODE_2);
        assertTrue("localNodeOnly=false should publish when source!=target", event.canPublish(ctx));
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private static PublishEventContext mockContext(int sourceNodeId, int targetNodeId) {
        PublishEventContext ctx = mock(PublishEventContext.class);
        when(ctx.getSourceNodeId()).thenReturn(sourceNodeId);
        when(ctx.getTargetNodeId()).thenReturn(targetNodeId);
        return ctx;
    }
}

