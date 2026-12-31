package com.sap.cx.boosters.easytype.persistence.impl;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.PK;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.persistence.property.PersistenceManager;
import de.hybris.platform.servicelayer.type.TypeService;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EasyTypePersistenceServiceImpl}, without a running platform.
 */
@UnitTest
class EasyTypePersistenceServiceImplUnitTest {

    @Test
    void clearComposedTypeOnThisNode_shouldLoadEachTypeAgainBeforeTheNextOneIsCleared() {
        final ComposedTypeModel cartEntry = type("CartEntry", 2L);
        final ComposedTypeModel orderEntry = type("OrderEntry", 3L);
        final ComposedTypeModel abstractEntry = type("AbstractOrderEntry", 1L);
        when(abstractEntry.getAllSubTypes()).thenReturn(List.of(cartEntry, orderEntry));
        final TypeService typeService = mock(TypeService.class);
        when(typeService.getTypeForCode("AbstractOrderEntry")).thenReturn(abstractEntry);
        final PersistenceManager persistenceManager = mock(PersistenceManager.class);
        final EasyTypePersistenceServiceImpl service = new EasyTypePersistenceServiceImpl() {
            @Override
            protected PersistenceManager getPersistenceManager() {
                return persistenceManager;
            }
        };
        service.setTypeService(typeService);

        service.clearComposedTypeOnThisNode("AbstractOrderEntry");

        final InOrder order = inOrder(persistenceManager);
        for (final ComposedTypeModel type : List.of(abstractEntry, cartEntry, orderEntry)) {
            final PK pk = type.getPk();
            final String code = type.getCode();
            order.verify(persistenceManager).clearComposedType(pk, code);
            order.verify(persistenceManager).getPersistenceInfo(pk);
        }
        order.verifyNoMoreInteractions();
    }

    private static ComposedTypeModel type(final String code, final long pk) {
        final ComposedTypeModel type = mock(ComposedTypeModel.class);
        when(type.getPk()).thenReturn(PK.fromLong(pk));
        when(type.getCode()).thenReturn(code);
        return type;
    }
}
