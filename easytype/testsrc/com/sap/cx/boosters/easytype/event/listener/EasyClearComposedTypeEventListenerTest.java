/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.event.listener;

import com.sap.cx.boosters.easytype.event.EasyClearComposedTypeEvent;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * Unit tests for {@link EasyClearComposedTypeEventListener}.
 */
@UnitTest
public class EasyClearComposedTypeEventListenerTest {

    /** Sending the event again from here would go round between the nodes for ever. */
    @Test
    void onEvent_shouldClearTheTypeOnlyOnThisNode() {
        final EasyTypePersistenceService persistenceService = mock(EasyTypePersistenceService.class);
        final EasyClearComposedTypeEventListener listener = new EasyClearComposedTypeEventListener();
        listener.setEasyTypePersistenceService(persistenceService);
        final EasyClearComposedTypeEvent event = new EasyClearComposedTypeEvent();
        event.setTypeCode("Product");

        listener.onEvent(event);

        verify(persistenceService).clearComposedTypeOnThisNode("Product");
        verifyNoMoreInteractions(persistenceService);
    }
}
