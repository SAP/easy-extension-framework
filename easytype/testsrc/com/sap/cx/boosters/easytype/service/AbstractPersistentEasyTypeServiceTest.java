/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service;

import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.data.AttributeType;
import com.sap.cx.boosters.easytype.persistence.data.ModifiersType;
import com.sap.cx.boosters.easytype.persistence.data.PersistenceType;
import com.sap.cx.boosters.easytype.service.itemtype.impl.EasyItemTypeServiceImpl;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.user.TitleModel;
import de.hybris.platform.servicelayer.model.ItemModelContext;
import de.hybris.platform.servicelayer.model.ItemModelInternalContext;
import groovy.lang.GroovyClassLoader;
import javassist.ClassPool;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
class AbstractPersistentEasyTypeServiceTest {

    @Test
    void theClassOfAnEasyExtensionIsNotRemembered() {
        final EasyTypesRegistry registry = mock(EasyTypesRegistry.class);
        final AbstractPersistentEasyTypeService<?, ?> service = new EasyItemTypeServiceImpl();
        service.setEasyTypesRegistry(registry);
        final Class<?> first = new GroovyClassLoader().parseClass("class EasyTitleModel extends " + TitleModel.class.getName() + " {}");
        doReturn(first, TitleModel.class).when(registry).getModelClass("EasyTitle");

        assertEquals(first, service.getInitialClassModel("EasyTitle"));
        // After its uninstallation, only the class of the super type is left
        assertEquals(TitleModel.class, service.getInitialClassModel("EasyTitle"));
    }

    @Test
    void theClassOfTheSuperTypeIsNotRemembered() {
        final EasyTypesRegistry registry = mock(EasyTypesRegistry.class);
        final AbstractPersistentEasyTypeService<?, ?> service = new EasyItemTypeServiceImpl();
        service.setEasyTypesRegistry(registry);
        final Class<?> own = new GroovyClassLoader().parseClass("class EasyTitleModel extends " + TitleModel.class.getName() + " {}");
        // A new type has the class of its super type until its own one is registered
        doReturn(TitleModel.class, own).when(registry).getModelClass("EasyTitle");

        assertEquals(TitleModel.class, service.getInitialClassModel("EasyTitle"));
        assertEquals(own, service.getInitialClassModel("EasyTitle"));
    }

    @Test
    void aSubTypeWithAClassInGroovyKeepsItWhenItsSuperTypeChanges() throws Exception {
        final EasyTypesRegistry registry = mock(EasyTypesRegistry.class);
        final AbstractPersistentEasyTypeService<?, ?> service = spy(new EasyItemTypeServiceImpl());
        service.setEasyTypesRegistry(registry);
        final Class<?> groovyClass = new GroovyClassLoader().parseClass("class EasyTitleModel extends " + TitleModel.class.getName() + " {}");
        doReturn(TitleModel.class).when(registry).getModelClass("Title");
        doReturn(groovyClass).when(registry).getModelClass("EasyTitle");
        final ComposedTypeModel subType = mock(ComposedTypeModel.class);
        when(subType.getCode()).thenReturn("EasyTitle");
        final ComposedTypeModel title = mock(ComposedTypeModel.class);
        when(title.getCode()).thenReturn("Title");
        when(title.getExtensionName()).thenReturn("core");
        when(title.getAllSubTypes()).thenReturn(Set.of(subType));
        doNothing().when(service).updateEasyTypeRegistry(any(), any());
        final ItemType type = new ItemType();
        type.setCode("Title");

        service.updateExistingItemType(type, title);

        verify(service).updateEasyTypeRegistry(eq("Title"), any());
        verify(service, never()).updateEasyTypeRegistry(eq("EasyTitle"), any());
    }

    @Test
    void aTypeWithAClassInGroovyIsRegisteredAgain() throws Exception {
        final EasyTypesRegistry registry = mock(EasyTypesRegistry.class);
        final AbstractPersistentEasyTypeService<?, ?> service = new EasyItemTypeServiceImpl();
        service.setEasyTypesRegistry(registry);
        final Class<?> groovyClass = new GroovyClassLoader().parseClass("class EasyTitleModel extends " + TitleModel.class.getName()
                + " { public static final String _TYPECODE = 'EasyTitle' }");
        doReturn(groovyClass).when(registry).getModelClass("EasyTitle");
        final ComposedTypeModel moved = mock(ComposedTypeModel.class);
        when(moved.getExtensionName()).thenReturn("removedextension");
        final ItemType type = new ItemType();
        type.setCode("EasyTitle");

        service.updateExistingItemType(type, moved);

        verify(registry).registerEasyType("EasyTitle");
    }

    @Test
    void aClassWithNewAttributesCanBeCreatedWithAndWithoutAContext() throws Exception {
        final EasyClassesRegistry classes = mock(EasyClassesRegistry.class);
        when(classes.getClassPool()).thenReturn(new ClassPool(true));
        when(classes.getGroovyClassLoader()).thenReturn(new GroovyClassLoader(getClass().getClassLoader()));
        final EasyTypesRegistry registry = mock(EasyTypesRegistry.class);
        when(registry.getEasyClassesRegistry()).thenReturn(classes);
        doReturn(TitleModel.class).when(registry).getModelClass("Title");
        final AbstractPersistentEasyTypeService<?, ?> service = new EasyItemTypeServiceImpl();
        service.setEasyTypesRegistry(registry);
        final AttributeType attribute = new AttributeType();
        attribute.setQualifier("easyLabel");
        attribute.setType("java.lang.String");
        attribute.setModifiers(new ModifiersType());

        service.updateEasyTypeRegistry("Title", Set.of(attribute));

        final ArgumentCaptor<Class<? extends ItemModel>> generated = ArgumentCaptor.captor();
        verify(registry).registerEasyType(eq("Title"), generated.capture());
        // The CMS of SAP Commerce creates a model without a context to read the classes of its attributes
        final ItemModel model = generated.getValue().getDeclaredConstructor().newInstance();
        generated.getValue().getMethod("setEasyLabel", String.class).invoke(model, "text");
        assertEquals("text", generated.getValue().getMethod("getEasyLabel").invoke(model));
        assertNotNull(generated.getValue().getDeclaredConstructor(ItemModelContext.class));
    }

    @Test
    void theAccessorsOfADynamicAttributeUseItsHandler() throws Exception {
        final Class<? extends ItemModel> generated = generate(dynamicAttribute("java.lang.String"));
        final ItemModelInternalContext context = mock(ItemModelInternalContext.class);
        final ItemModel model = generated.getDeclaredConstructor(ItemModelContext.class).newInstance(context);
        when(context.getDynamicValue(model, "easyLabel")).thenReturn("computed");

        assertEquals("computed", generated.getMethod("getEasyLabel").invoke(model));
        generated.getMethod("setEasyLabel", String.class).invoke(model, "text");

        verify(context).setDynamicValue(model, "easyLabel", "text");
        verify(context, never()).setPropertyValue(any(), any());
    }

    @Test
    void theAccessorsOfALocalizedDynamicAttributeUseItsHandler() throws Exception {
        final Class<? extends ItemModel> generated = generate(dynamicAttribute("localized:java.lang.String"));
        final ItemModelInternalContext context = mock(ItemModelInternalContext.class);
        final ItemModel model = generated.getDeclaredConstructor(ItemModelContext.class).newInstance(context);
        when(context.getLocalizedDynamicValue(model, "easyLabel", Locale.GERMAN)).thenReturn("berechnet");
        when(context.getLocalizedDynamicValue(model, "easyLabel", null)).thenReturn("computed");

        assertEquals("berechnet", generated.getMethod("getEasyLabel", Locale.class).invoke(model, Locale.GERMAN));
        assertEquals("computed", generated.getMethod("getEasyLabel").invoke(model));
        generated.getMethod("setEasyLabel", String.class, Locale.class).invoke(model, "text", Locale.GERMAN);

        verify(context).setLocalizedDynamicValue(model, "easyLabel", Locale.GERMAN, "text");
    }

    private static AttributeType dynamicAttribute(final String type) {
        final PersistenceType persistence = new PersistenceType();
        persistence.setType("dynamic");
        persistence.setAttributeHandler("easyLabelHandler");
        final AttributeType attribute = new AttributeType();
        attribute.setQualifier("easyLabel");
        attribute.setType(type);
        attribute.setModifiers(new ModifiersType());
        attribute.setPersistence(persistence);
        return attribute;
    }

    private static Class<? extends ItemModel> generate(final AttributeType attribute) throws Exception {
        final EasyClassesRegistry classes = mock(EasyClassesRegistry.class);
        when(classes.getClassPool()).thenReturn(new ClassPool(true));
        when(classes.getGroovyClassLoader()).thenReturn(new GroovyClassLoader(AbstractPersistentEasyTypeServiceTest.class.getClassLoader()));
        final EasyTypesRegistry registry = mock(EasyTypesRegistry.class);
        when(registry.getEasyClassesRegistry()).thenReturn(classes);
        doReturn(TitleModel.class).when(registry).getModelClass("Title");
        final AbstractPersistentEasyTypeService<?, ?> service = new EasyItemTypeServiceImpl();
        service.setEasyTypesRegistry(registry);
        service.updateEasyTypeRegistry("Title", Set.of(attribute));
        final ArgumentCaptor<Class<? extends ItemModel>> generated = ArgumentCaptor.captor();
        verify(registry).registerEasyType(eq("Title"), generated.capture());
        return generated.getValue();
    }
}
