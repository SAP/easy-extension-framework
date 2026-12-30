/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.service.enumeration.impl;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easytype.enums.data.EnumType;
import com.sap.cx.boosters.easytype.enums.data.EnumValueType;
import com.sap.cx.boosters.easytype.persistence.data.LocalizedConfig;
import com.sap.cx.boosters.easytype.service.EasyTypeService;

import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel;
import de.hybris.platform.core.model.enumeration.EnumerationValueModel;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.type.TypeService;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Integration tests for {@link EasyEnumServiceImpl}.
 * <p>
 * Verifies enum type and enum value creation against a live Commerce tenant,
 * including the fix for issue #33: a value code already used by a different
 * enumeration type must not cause a uniqueness-interceptor exception.
 * </p>
 */
@IntegrationTest
@Transactional
public class EasyEnumServiceImplIntegrationTest extends ServicelayerJUnit5BaseTest {

    /**
     * Value code that already exists in the platform-defined {@code OrderStatus} enumeration
     * (declared in core-items.xml). Used to exercise the cross-type duplicate detection.
     */
    private static final String EXISTING_PLATFORM_VALUE_CODE = "CANCELLED";

    private static final String NEW_ENUM_TYPE_CODE = "EasyTestDeliverySlotStatus";

    @Resource
    private EasyTypeService<EnumType, EnumerationMetaTypeModel> easyEnumService;

    @Resource
    private TypeService typeService;

    /**
     * Issue #33 regression test.
     * Creating a new enumeration whose value codes overlap with codes already used in a
     * different platform enumeration must complete without any exception.  Before the fix,
     * this scenario triggered a uniqueness-interceptor exception on {@code modelService.save()}.
     */
    @Test
    void createOrUpdate_newEnumWithValueCodeAlreadyUsedInAnotherType_shouldNotThrow() {
        // Precondition: CANCELLED already exists in OrderStatus (platform-defined)
        assertThatCode(() -> typeService.getEnumerationValue("OrderStatus", EXISTING_PLATFORM_VALUE_CODE))
                .as("Precondition: CANCELLED must already exist in OrderStatus")
                .doesNotThrowAnyException();

        EnumType enumType = buildEnumTypeWithValue(
            EXISTING_PLATFORM_VALUE_CODE,
                "Cancelled"
        );

        // Must not throw — specifically must not hit the platform uniqueness interceptor
        assertThatCode(() -> easyEnumService.createOrUpdate(enumType))
                .as("createOrUpdate must not throw when value code already exists in another enumeration")
                .doesNotThrowAnyException();
        assertThat(typeService.getEnumerationValue(NEW_ENUM_TYPE_CODE, EXISTING_PLATFORM_VALUE_CODE).getItemtype())
                .as("the new enumeration has a value of its own").isEqualTo(NEW_ENUM_TYPE_CODE);
    }

    /**
     * After creating the enum type the meta-type record must be retrievable.
     */
    @Test
    void createOrUpdate_newEnum_shouldPersistEnumerationType() throws EasyCoreException {
        EnumType enumType = buildEnumType();

        easyEnumService.createOrUpdate(enumType);

        EnumerationMetaTypeModel persisted = typeService.getEnumerationTypeForCode(NEW_ENUM_TYPE_CODE);
        assertNotNull(persisted, "EnumerationMetaTypeModel must exist after createOrUpdate");
        assertThat(persisted.getCode()).isEqualTo(NEW_ENUM_TYPE_CODE);
    }

    /**
     * A genuinely new value code (not shared by any other enum) must be created normally.
     */
    @Test
    void createOrUpdate_newEnum_withTrulyNewValueCode_shouldCreateEnumValue() throws EasyCoreException {
        String uniqueValueCode = "EASY_TEST_UNIQUE_STATUS_VALUE";

        // Precondition: value must not already exist
        assertThatCode(() -> typeService.getEnumerationValue(EnumerationValueModel._TYPECODE, uniqueValueCode))
                .as("Precondition: test value must not already exist globally")
                .isInstanceOf(UnknownIdentifierException.class);

        EnumType enumType = buildEnumTypeWithValue(uniqueValueCode, "Unique Status");

        easyEnumService.createOrUpdate(enumType);

        // The value must now exist within the new enum type
        EnumerationValueModel created = typeService.getEnumerationValue(NEW_ENUM_TYPE_CODE, uniqueValueCode);
        assertNotNull(created);
        assertThat(created.getCode()).isEqualTo(uniqueValueCode);
    }

    /**
     * Calling createOrUpdate twice for the same enum type must be idempotent.
     */
    @Test
    void createOrUpdate_calledTwice_shouldBeIdempotent() {
        EnumType enumType = buildEnumType();

        assertThatCode(() -> {
            easyEnumService.createOrUpdate(enumType);
            easyEnumService.createOrUpdate(enumType);
        })
                .as("createOrUpdate must be idempotent when called twice for the same type")
                .doesNotThrowAnyException();
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private static EnumType buildEnumType() {
        EnumType enumType = new EnumType();
        enumType.setCode(EasyEnumServiceImplIntegrationTest.NEW_ENUM_TYPE_CODE);
        LocalizedConfig name = new LocalizedConfig();
        name.setLang("en");
        name.setValue(EasyEnumServiceImplIntegrationTest.NEW_ENUM_TYPE_CODE);
        enumType.setName(Set.of(name));
        return enumType;
    }

    private static EnumType buildEnumTypeWithValue(String valueCode, String valueName) {
        EnumType enumType = buildEnumType();
        EnumValueType valueType = new EnumValueType();
        valueType.setCode(valueCode);
        LocalizedConfig name = new LocalizedConfig();
        name.setLang("en");
        name.setValue(valueName);
        valueType.setName(Set.of(name));
        enumType.setValues(Set.of(valueType));
        return enumType;
    }
}
