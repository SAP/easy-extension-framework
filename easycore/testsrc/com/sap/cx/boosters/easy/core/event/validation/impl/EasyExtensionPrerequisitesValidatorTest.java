/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.event.validation.impl;

import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
@SuppressWarnings("unchecked")
class EasyExtensionPrerequisitesValidatorTest {

    private final GenericDao<EasyExtensionModel> dao = mock(GenericDao.class);
    private final EasyExtensionPrerequisitesValidator validator = new EasyExtensionPrerequisitesValidator();

    @Test
    void dependentsAreNamed() {
        validator.setEasyExtensionGenericDao(dao);
        final EasyExtensionModel base = extension("base");
        final EasyExtensionModel top = extension("top", "base");
        final EasyExtensionModel notes = extension("notes", "shop:base");
        final List<EasyExtensionModel> installed = List.of(top, notes, extension("other", "top"), base);
        when(dao.find(anyMap())).thenReturn(installed);

        assertEquals(List.of(notes, top), validator.findDirectDependents(base));
        assertEquals(List.of("This extension has dependent installed extensions: 'notes', 'top'. Can't uninstall it. Please uninstall dependent extensions before uninstalling it."),
                validator.findDependentProblems(base));
        assertEquals(List.of(), validator.findDependentProblems(notes));
    }

    private static EasyExtensionModel extension(final String id, final String... requires) {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getId()).thenReturn(id);
        when(extension.getGroupId()).thenReturn("shop");
        when(extension.getRequires()).thenReturn(Map.of(ExtensionDependencyType.EASY, Set.of(requires)));
        return extension;
    }
}
