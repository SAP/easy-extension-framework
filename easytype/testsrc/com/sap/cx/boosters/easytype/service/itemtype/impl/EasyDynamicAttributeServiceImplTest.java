/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * A dynamic attribute without its handler blocks all items of its type, for example all carts.
 */
@UnitTest
class EasyDynamicAttributeServiceImplTest {

    private static final String DYNAMIC = "{'qualifier':'slot','persistence':{'type':'dynamic','attributeHandler':'slotHandler'}}";
    private static final String OTHER_HANDLER = "{'qualifier':'slot','persistence':{'type':'dynamic','attributeHandler':'otherHandler'}}";
    private static final String PERSISTENT = "{'qualifier':'slot','persistence':{'type':'property'}}";
    private static final String WITHOUT_PERSISTENCE = "{'qualifier':'slot'}";

    private final TypeService typeService = mock(TypeService.class);
    private final ModelService modelService = mock(ModelService.class);
    private final EasyTypePersistenceService easyTypePersistenceService = mock(EasyTypePersistenceService.class);
    private final AttributeDescriptorModel descriptor = mock(AttributeDescriptorModel.class);
    private final EasyDynamicAttributeServiceImpl service = new EasyDynamicAttributeServiceImpl();

    @BeforeEach
    void setUp() {
        service.setTypeService(typeService);
        service.setModelService(modelService);
        service.setEasyTypePersistenceService(easyTypePersistenceService);
        when(typeService.getAttributeDescriptor("Cart", "slot")).thenReturn(descriptor);
        when(descriptor.getExtensionName()).thenReturn("easytype");
        when(descriptor.getAttributeHandler()).thenReturn("slotHandler");
    }

    @Test
    void uninstallationRemovesTheAttribute() throws Exception {
        service.removeUnused(cartWith(DYNAMIC), null);

        verify(modelService).remove(descriptor);
        verify(easyTypePersistenceService).clearComposedType("Cart");
    }

    @Test
    void updateRemovesAnAttributeThatIsGoneOrPersistentNow() throws Exception {
        service.removeUnused(cartWith(DYNAMIC), cartWith(PERSISTENT));

        verify(modelService).remove(descriptor);
    }

    @Test
    void updateKeepsAnAttributeWithAnotherHandler() throws Exception {
        service.removeUnused(cartWith(DYNAMIC), cartWith(OTHER_HANDLER));

        verifyNoInteractions(modelService);
    }

    @Test
    void persistentAttributesHaveDataAndStay() throws Exception {
        service.removeUnused(cartWith(PERSISTENT), null);
        service.removeUnused(cartWith(WITHOUT_PERSISTENCE), null);
        service.removeUnused(new EasyTypeDefinition(), null);
        service.removeUnused(null, null);

        verifyNoInteractions(modelService);
    }

    @ParameterizedTest(name = "attribute of {0} with handler {1}")
    @CsvSource({"basecommerce, slotHandler", "easytype, handlerOfAnotherExtension", "easytype,"})
    void attributeOfSomebodyElseStays(final String extensionName, final String handler) throws Exception {
        when(descriptor.getExtensionName()).thenReturn(extensionName);
        when(descriptor.getAttributeHandler()).thenReturn(handler);

        service.removeUnused(cartWith(DYNAMIC), null);

        verify(modelService, never()).remove(any(Object.class));
    }

    @Test
    void attributeThatAnotherNodeHasRemovedIsNoError() throws Exception {
        when(typeService.getAttributeDescriptor("Cart", "slot")).thenThrow(new UnknownIdentifierException("gone"));

        service.removeUnused(cartWith(DYNAMIC), null);

        verifyNoInteractions(modelService);
    }

    private static EasyTypeDefinition cartWith(final String attribute) throws Exception {
        return new ObjectMapper().readValue("{'itemtypes':[{'code':'Cart','attributes':[%s]}]}".formatted(attribute).replace('\'', '"'), EasyTypeDefinition.class);
    }
}
