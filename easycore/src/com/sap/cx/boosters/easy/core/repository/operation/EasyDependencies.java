/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.operation;

import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.collections4.SetUtils;

import java.util.Set;

/**
 * Reads the easy extensions that an easy extension requires.
 */
public final class EasyDependencies {

    private EasyDependencies() {
        // Only static methods
    }

    /**
     * @param extension the extension
     * @return the required extensions as they are in its easy.json: "groupId:id" or "id"
     */
    public static Set<String> getRequired(final EasyExtensionModel extension) {
        return SetUtils.emptyIfNull(MapUtils.emptyIfNull(extension.getRequires()).get(ExtensionDependencyType.EASY));
    }

    /**
     * @param extension the extension
     * @param other     the other extension
     * @return true if the extension directly requires the other one
     */
    public static boolean requires(final EasyExtensionModel extension, final EasyExtensionModel other) {
        return getRequired(extension).stream().anyMatch(required -> matches(other, required));
    }

    /**
     * @param extension the extension
     * @param required  a required extension: "groupId:id" or "id"
     * @return true if the extension is the required one
     */
    public static boolean matches(final EasyExtensionModel extension, final String required) {
        return required.equals(extension.getId()) || required.equals(extension.getGroupId() + ":" + extension.getId());
    }

}
