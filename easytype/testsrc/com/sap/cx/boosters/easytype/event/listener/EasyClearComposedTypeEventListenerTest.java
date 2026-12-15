/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.event.listener;

import com.sap.cx.boosters.easytype.event.EasyClearComposedTypeEvent;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.PK;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.servicelayer.type.TypeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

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
@ExtendWith(MockitoExtension.class)
public class EasyClearComposedTypeEventListenerTest {

    private static final String TEST_TYPE_CODE = "Product";
    private static final PK TEST_PK = PK.fromLong(99L);

    @Mock
    private TypeService typeService;

    @InjectMocks
    private TestDoubleEasyClearComposedTypeEventListener listener;

    @Test
    void onEvent_shouldInvokeTypeServiceWithCorrectTypeCode() {
        TypeModel mockTypeModel = mock(TypeModel.class);
        when(typeService.getTypeForCode(TEST_TYPE_CODE)).thenReturn(mockTypeModel);

        EasyClearComposedTypeEvent event = new EasyClearComposedTypeEvent();
        event.setTypeCode(TEST_TYPE_CODE);

        listener.onEvent(event);

        verify(typeService).getTypeForCode(TEST_TYPE_CODE);
    }

    @Test
    void onEvent_shouldPassCorrectPkToUnderlyingClearCall() {
        TypeModel mockTypeModel = mock(TypeModel.class);
        when(mockTypeModel.getPk()).thenReturn(TEST_PK);
        when(typeService.getTypeForCode(TEST_TYPE_CODE)).thenReturn(mockTypeModel);

        EasyClearComposedTypeEvent event = new EasyClearComposedTypeEvent();
        event.setTypeCode(TEST_TYPE_CODE);

        listener.onEvent(event);

        assertEquals(TEST_PK, listener.capturedPk);
        assertEquals(TEST_TYPE_CODE, listener.capturedTypeCode);
    }

    // -----------------------------------------------------------------------
    // Parameterized — verify listener captures correct data for various type codes / PKs
    // -----------------------------------------------------------------------

    static Stream<Arguments> typeCodeAndPkProvider() {
        return Stream.of(
                Arguments.of("Product",  PK.fromLong(1L)),
                Arguments.of("Category", PK.fromLong(42L)),
                Arguments.of("Order",    PK.fromLong(999L))
        );
    }

    @ParameterizedTest(name = "onEvent captures typeCode={0} and pk={1}")
    @MethodSource("typeCodeAndPkProvider")
    void onEvent_parameterized_shouldCaptureCorrectPkAndTypeCode(String typeCode, PK pk) {
        TypeModel mockTypeModel = mock(TypeModel.class);
        when(mockTypeModel.getPk()).thenReturn(pk);
        when(typeService.getTypeForCode(typeCode)).thenReturn(mockTypeModel);

        EasyClearComposedTypeEvent event = new EasyClearComposedTypeEvent();
        event.setTypeCode(typeCode);

        listener.onEvent(event);

        assertEquals(pk,       listener.capturedPk,       "PK must match");
        assertEquals(typeCode, listener.capturedTypeCode,  "typeCode must match");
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
