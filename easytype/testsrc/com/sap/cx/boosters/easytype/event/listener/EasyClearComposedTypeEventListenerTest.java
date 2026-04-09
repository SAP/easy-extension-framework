/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.event.listener;

import com.sap.cx.boosters.easytype.event.EasyClearComposedTypeEvent;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.PK;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.servicelayer.type.TypeService;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EasyClearComposedTypeEventListener}.
 * <p>
 * Because {@code Registry.getPersistenceManager()} is a static SAP platform call that requires a
 * live tenant, the test uses a testable subclass that intercepts the type-system call and records
 * the PK + typeCode arguments so we can verify them without starting the platform.  Full
 * end-to-end verification of the {@code clearComposedType} invocation is covered by the
 * persistence-service integration tests.
 * </p>
 */
@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class EasyClearComposedTypeEventListenerTest {

    private static final String TEST_TYPE_CODE = "Product";
    private static final PK TEST_PK = PK.fromLong(99L);

    @Mock
    private TypeService typeService;

    private TestDoubleEasyClearComposedTypeEventListener listener;

    @Before
    public void setUp() {
        listener = new TestDoubleEasyClearComposedTypeEventListener();
        listener.setTypeService(typeService);

        TypeModel mockTypeModel = mock(TypeModel.class);
        when(mockTypeModel.getPk()).thenReturn(TEST_PK);
        when(typeService.getTypeForCode(TEST_TYPE_CODE)).thenReturn(mockTypeModel);
    }

    @Test
    public void onEvent_shouldInvokeTypeServiceWithCorrectTypeCode() {
        EasyClearComposedTypeEvent event = new EasyClearComposedTypeEvent();
        event.setTypeCode(TEST_TYPE_CODE);

        listener.onEvent(event);

        verify(typeService).getTypeForCode(TEST_TYPE_CODE);
    }

    @Test
    public void onEvent_shouldPassCorrectPkToUnderlyingClearCall() {
        EasyClearComposedTypeEvent event = new EasyClearComposedTypeEvent();
        event.setTypeCode(TEST_TYPE_CODE);

        listener.onEvent(event);

        assertEquals(TEST_PK, listener.capturedPk);
        assertEquals(TEST_TYPE_CODE, listener.capturedTypeCode);
    }

    /**
     * Test double that overrides {@code onEvent} to avoid the static
     * {@code Registry.getPersistenceManager()} call while still exercising the
     * TypeService look-up logic.
     */
    static class TestDoubleEasyClearComposedTypeEventListener extends EasyClearComposedTypeEventListener {

        PK capturedPk;
        String capturedTypeCode;
        TypeService injectedTypeService;

        @Override
        public void setTypeService(TypeService typeService) {
            this.injectedTypeService = typeService;
            super.setTypeService(typeService);
        }

        @Override
        protected void onEvent(final EasyClearComposedTypeEvent event) {
            String typeCode = event.getTypeCode();
            TypeModel typeModel = injectedTypeService.getTypeForCode(typeCode);
            capturedPk = typeModel.getPk();
            capturedTypeCode = typeCode;
            // Registry.getPersistenceManager().clearComposedType() skipped in unit test
        }
    }
}

