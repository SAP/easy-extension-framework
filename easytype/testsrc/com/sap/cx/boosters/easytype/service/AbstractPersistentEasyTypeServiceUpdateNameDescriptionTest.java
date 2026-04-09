/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.service;

import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.data.LocalizedConfig;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the {@code updateNameAndDescription} override in
 * {@link AbstractPersistentEasyTypeService}.
 * <p>
 * Regression tests for Bug #2 fix: the original code incorrectly iterated
 * {@code type.getName()} (instead of {@code type.getDescription()}) when setting
 * localised description values.  These tests confirm the corrected behaviour.
 * </p>
 */
@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class AbstractPersistentEasyTypeServiceUpdateNameDescriptionTest {

    @Mock
    private CommonI18NService commonI18NService;

    private TestableAbstractPersistentEasyTypeService service;

    @Before
    public void setUp() {
        service = new TestableAbstractPersistentEasyTypeService();
        service.setCommonI18NService(commonI18NService);
        when(commonI18NService.getLocaleForIsoCode("en")).thenReturn(Locale.ENGLISH);
        when(commonI18NService.getLocaleForIsoCode("de")).thenReturn(Locale.GERMAN);
    }

    // -----------------------------------------------------------------------
    // updateNameAndDescription — description taken from type.getDescription()
    // -----------------------------------------------------------------------

    @Test
    public void updateNameAndDescription_withExplicitDescription_shouldSetDescriptionFromDescriptionField() {
        ComposedTypeModel model = mock(ComposedTypeModel.class);

        // Only set description (not name) to isolate the description path
        ItemType type = new ItemType();
        type.setCode("MyType");

        LocalizedConfig descConfig = new LocalizedConfig();
        descConfig.setLang("en");
        descConfig.setValue("My Description Value");
        type.setDescription(Set.of(descConfig));

        service.updateNameAndDescription(type, model, "MyType");

        // Description should come from the description field
        verify(model).setDescription("My Description Value", Locale.ENGLISH);
    }

    @Test
    public void updateNameAndDescription_withMultiLocaleDescription_shouldSetAllLocales() {
        ComposedTypeModel model = mock(ComposedTypeModel.class);

        ItemType type = new ItemType();
        type.setCode("MyType");

        LocalizedConfig enDesc = new LocalizedConfig();
        enDesc.setLang("en");
        enDesc.setValue("English Description");

        LocalizedConfig deDesc = new LocalizedConfig();
        deDesc.setLang("de");
        deDesc.setValue("German Description");

        type.setDescription(Set.of(enDesc, deDesc));

        service.updateNameAndDescription(type, model, "MyType");

        verify(model).setDescription("English Description", Locale.ENGLISH);
        verify(model).setDescription("German Description", Locale.GERMAN);
    }

    @Test
    public void updateNameAndDescription_withNoDescription_shouldFallBackToNameAsDescription() {
        ComposedTypeModel model = mock(ComposedTypeModel.class);
        // Simulate model.getName() returning the already-set name
        when(model.getName()).thenReturn("MyType Name");

        ItemType type = new ItemType();
        type.setCode("MyType");
        // description is empty/null → should fall back to model.getName()

        LocalizedConfig nameConfig = new LocalizedConfig();
        nameConfig.setLang("en");
        nameConfig.setValue("MyType Name");
        type.setName(Set.of(nameConfig));

        service.updateNameAndDescription(type, model, "MyType");

        // When description list is empty, setDescription(model.getName()) should be called
        verify(model).setDescription("MyType Name");
    }

    @Test
    public void updateNameAndDescription_descriptionShouldNeverBeSetFromNameField() {
        // Regression test: the bug was iterating type.getName() when setting description
        // This test uses a type where name != description to expose the bug.
        ComposedTypeModel model = mock(ComposedTypeModel.class);

        ItemType type = new ItemType();
        type.setCode("MyType");

        LocalizedConfig nameConfig = new LocalizedConfig();
        nameConfig.setLang("en");
        nameConfig.setValue("Name Value");  // different from description

        LocalizedConfig descConfig = new LocalizedConfig();
        descConfig.setLang("en");
        descConfig.setValue("Description Value");  // correct description

        type.setName(Set.of(nameConfig));
        type.setDescription(Set.of(descConfig));

        service.updateNameAndDescription(type, model, "MyType");

        // Description should use "Description Value", NOT "Name Value"
        verify(model).setDescription("Description Value", Locale.ENGLISH);
    }

    // -----------------------------------------------------------------------
    // Minimal testable concrete subclass
    // -----------------------------------------------------------------------

    static class TestableAbstractPersistentEasyTypeService
            extends AbstractPersistentEasyTypeService<ItemType, ComposedTypeModel> {

        @Override
        public ComposedTypeModel createOrUpdate(ItemType type) {
            return null;
        }

        @Override
        protected String prepareDDLForType(ItemType type, String deploymentTypeCode) {
            return null;
        }

        @Override
        protected void updateJNDIName(Map<String, String> valuesMap, String typeCode) {
            // no-op for testing
        }

        @Override
        protected void updatePackageAndSuperName(Map<String, String> valuesMap) {
            // no-op for testing
        }

        // Make the protected method accessible for testing
        @Override
        public void updateNameAndDescription(ItemType type, ComposedTypeModel model, String defaultName) {
            super.updateNameAndDescription(type, model, defaultName);
        }
    }
}

