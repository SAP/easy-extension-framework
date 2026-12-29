/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.types.impl;

import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.data.AbstractPersistentEasyType;
import com.sap.cx.boosters.easytype.persistence.data.DeploymentType;
import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.type.TypeService;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Uses the real list of reserved type codes of SAP Commerce.
 */
@UnitTest
class EasyTypeCodeValidatorImplTest {

    private final TypeService typeService = mock(TypeService.class);

    private final EasyTypePersistenceService persistenceService = mock(EasyTypePersistenceService.class);

    private final EasyTypeCodeValidatorImpl validator = new EasyTypeCodeValidatorImpl();

    private final Map<Integer, String> used = new HashMap<>();

    @BeforeEach
    void setUp() {
        when(typeService.getTypeForCode(anyString())).thenThrow(new UnknownIdentifierException("new"));
        when(persistenceService.getItemJNDIName(anyString())).thenAnswer(call -> "de.persistence.easytype_" + call.getArgument(0));
        when(persistenceService.getRelationJNDIName(anyString())).thenAnswer(call -> "de.persistence.link.easytype_" + call.getArgument(0));
        when(persistenceService.getUsedTypeCodes()).thenReturn(used);
        validator.setTypeService(typeService);
        validator.setEasyTypePersistenceService(persistenceService);
    }

    @ParameterizedTest
    @ValueSource(ints = {10500, 14000, 25000, 32500})
    void freeCodeIsAccepted(final int typeCode) {
        assertDoesNotThrow(() -> this.validate(item("One", typeCode)));
    }

    @ParameterizedTest
    @CsvSource({"-1,reserved by SAP", "0,reserved by SAP", "45,reserved by SAP", "10000,reserved by SAP",
            "26000,reserved by SAP for 'DimValInfo'", "32768,higher than 32767", "90000,higher than 32767"})
    void codeOutsideTheAllowedRangeOrReservedIsRefused(final int typeCode, final String reason) {
        final String message = this.failure(item("One", typeCode));

        assertTrue(message.contains(typeCode + " of type 'One' is " + reason), message);
    }

    @Test
    void usedCodeIsRefused() {
        used.put(25000, "de.hybris.platform.persistence.easytype_Other");

        final String message = this.failure(item("One", 25000));

        assertTrue(message.contains("25000 of type 'One' is already used by 'easytype_Other'"), message);
    }

    @Test
    void newVersionWithTheSameCodeIsAccepted() {
        used.put(25000, "de.persistence.easytype_One");

        assertDoesNotThrow(() -> this.validate(item("One", 25000)));
    }

    @Test
    void codeOfTwoTypesInTheFileIsRefused() {
        final String message = this.failure(item("One", 25000), relation("Two", 25000));

        assertTrue(message.contains("25000 of type 'Two' is also the code of type 'One' in the same file"), message);
    }

    @Test
    void relationIsChecked() {
        final String message = this.failure(relation("One2Two", 7));

        assertTrue(message.contains("7 of type 'One2Two' is reserved by SAP"), message);
    }

    @Test
    void allProblemsAreNamedTogether() {
        used.put(25000, "de.hybris.platform.persistence.easytype_Other");

        final String message = this.failure(item("One", 45), item("Two", 25000), item("Three", 25002), relation("Four", 26000));

        assertTrue(message.contains("'One'") && message.contains("'Two'") && message.contains("'Four'"), message);
        assertFalse(message.contains("'Three'"), message);
    }

    @Test
    void existingTypeKeepsItsReservedCode() {
        // Installed before this check existed
        used.put(26000, "de.persistence.easytype_Old");

        assertDoesNotThrow(() -> this.validate(item("Old", 26000)));
    }

    @Test
    void newVersionWithAnotherCodeForAnExistingTypeIsRefused() {
        used.put(25000, "de.persistence.easytype_One");
        used.put(25001, "de.persistence.link.easytype_One2Two");

        final String message = this.failure(item("One", 25010), relation("One2Two", 25011));

        assertTrue(message.contains("25010 of type 'One' can't replace its code 25000"), message);
        assertTrue(message.contains("25011 of type 'One2Two' can't replace its code 25001"), message);
    }

    @Test
    void newVersionWithANewTypeIsChecked() {
        used.put(25000, "de.persistence.easytype_One");

        final String message = this.failure(item("One", 25000), item("Two", 45));

        assertTrue(message.contains("45 of type 'Two' is reserved by SAP"), message);
        assertFalse(message.contains("'One'"), message);
    }

    @Test
    void newTypeWithTheCodeOfAnExistingOneIsRefused() {
        used.put(25000, "de.persistence.easytype_One");

        final String message = this.failure(item("One", 25000), item("Two", 25000));

        assertTrue(message.contains("25000 of type 'Two' is already used by 'easytype_One'"), message);
    }

    @Test
    void typeOfSapCommerceIsNotChecked() {
        doReturn(mock(TypeModel.class)).when(typeService).getTypeForCode("Order");

        assertDoesNotThrow(() -> this.validate(item("Order", 45)));
    }

    @Test
    void typesWithoutOwnTableOrCodeAreNotChecked() {
        final ItemType subtype = item("Sub", 45);
        subtype.setSuperType("Product");
        final ItemType automatic = item("Automatic", null);
        final ItemType withoutDeployment = item("None", null);
        withoutDeployment.setDeployment(null);

        assertDoesNotThrow(() -> this.validate(subtype, automatic, withoutDeployment));
    }

    @Test
    void emptyDefinitionIsAccepted() {
        assertDoesNotThrow(() -> validator.validate(new EasyTypeDefinition()));
    }

    private String failure(final AbstractPersistentEasyType... types) {
        return assertThrows(ValidationException.class, () -> this.validate(types)).getMessage();
    }

    private void validate(final AbstractPersistentEasyType... types) {
        final Set<ItemType> items = new LinkedHashSet<>();
        final Set<Relation> relations = new LinkedHashSet<>();
        for (final AbstractPersistentEasyType type : List.of(types)) {
            if (type instanceof Relation relation) {
                relations.add(relation);
            } else {
                items.add((ItemType) type);
            }
        }
        final EasyTypeDefinition definition = new EasyTypeDefinition();
        definition.setItemtypes(items);
        definition.setRelations(relations);
        validator.validate(definition);
    }

    private static ItemType item(final String code, final Integer typeCode) {
        return withTypeCode(new ItemType(), code, typeCode);
    }

    private static Relation relation(final String code, final Integer typeCode) {
        return withTypeCode(new Relation(), code, typeCode);
    }

    private static <T extends AbstractPersistentEasyType> T withTypeCode(final T type, final String code, final Integer typeCode) {
        type.setCode(code);
        final DeploymentType deployment = new DeploymentType();
        deployment.setTypecode(typeCode);
        type.setDeployment(deployment);
        return type;
    }

}
