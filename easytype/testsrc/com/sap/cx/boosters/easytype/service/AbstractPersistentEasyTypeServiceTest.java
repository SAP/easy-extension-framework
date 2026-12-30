/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service;

import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.service.itemtype.impl.EasyItemTypeServiceImpl;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.user.TitleModel;
import groovy.lang.GroovyClassLoader;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

}
