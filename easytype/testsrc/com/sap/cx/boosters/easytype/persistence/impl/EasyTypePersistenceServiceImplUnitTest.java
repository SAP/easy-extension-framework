package com.sap.cx.boosters.easytype.persistence.impl;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.PK;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.servicelayer.type.TypeService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EasyTypePersistenceServiceImpl}, without a running platform.
 */
@UnitTest
class EasyTypePersistenceServiceImplUnitTest {

    @Test
    void clearComposedTypeOnThisNode_shouldAlsoClearSubTypes() {
        final ComposedTypeModel cartEntry = type("CartEntry", 2L);
        final ComposedTypeModel abstractEntry = type("AbstractOrderEntry", 1L);
        when(abstractEntry.getAllSubTypes()).thenReturn(List.of(cartEntry));
        final TypeService typeService = mock(TypeService.class);
        when(typeService.getTypeForCode("AbstractOrderEntry")).thenReturn(abstractEntry);
        final List<String> cleared = new ArrayList<>();
        final EasyTypePersistenceServiceImpl service = new EasyTypePersistenceServiceImpl() {
            @Override
            protected void clearPersistenceInfo(final PK pk, final String typeCode) {
                cleared.add(typeCode + " " + pk);
            }
        };
        service.setTypeService(typeService);

        service.clearComposedTypeOnThisNode("AbstractOrderEntry");

        assertEquals(List.of("AbstractOrderEntry 1", "CartEntry 2"), cleared);
    }

    private static ComposedTypeModel type(final String code, final long pk) {
        final ComposedTypeModel type = mock(ComposedTypeModel.class);
        when(type.getPk()).thenReturn(PK.fromLong(pk));
        when(type.getCode()).thenReturn(code);
        return type;
    }
}
