/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.operation;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.BooleanUtils;

import java.util.Map;
import java.util.Objects;

/**
 * The actions for all extensions of a repository.
 */
public final class EasyRepositoryOperations {

    /**
     * The type of the event of the repository, and the type of the events that it starts for the extensions.
     */
    public static final Map<EasyEventTypeEnum, EasyEventTypeEnum> TYPES = Map.of(
            EasyEventTypeEnum.INSTALL_REPOSITORY, EasyEventTypeEnum.INSTALL_EXTENSION,
            EasyEventTypeEnum.REINSTALL_REPOSITORY, EasyEventTypeEnum.REINSTALL_EXTENSION,
            EasyEventTypeEnum.UNINSTALL_REPOSITORY, EasyEventTypeEnum.UNINSTALL_EXTENSION);

    private EasyRepositoryOperations() {
        // Only constants and static methods
    }

    public static boolean isRepositoryOperation(final EasyEventTypeEnum type) {
        return null != type && TYPES.containsKey(type);
    }

    /**
     * An installation of all extensions takes those that are not installed, and those with another available version or commit.
     */
    public static boolean isInstallationNeeded(final EasyExtensionModel extension) {
        if (BooleanUtils.isTrue(extension.getOrphaned())) {
            return false;
        }
        final Map<ExtensionVersionType, String> revision = MapUtils.emptyIfNull(extension.getRevision());
        return !BooleanUtils.isTrue(extension.getInstalled())
                || !Objects.equals(revision.get(ExtensionVersionType.INSTALLED), revision.get(ExtensionVersionType.AVAILABLE));
    }

}
