/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.administration;

import com.sap.cx.boosters.easy.core.data.EasyExtensionOperationPlanData;
import com.sap.cx.boosters.easy.core.data.EasyRepositoryOperationPlanData;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;

import java.util.Map;
import java.util.Set;

/**
 * What the administration console and the Admin API do in the same way.
 */
public interface EasyAdministrationService {

    /**
     * Shows what an action for all extensions of a repository would do, without doing it.
     *
     * @param repositoryCode     the code of the repository
     * @param type               the action
     * @param excludedExtensions the ids of extensions that are left out of an installation
     * @return the extensions in the order in which they are processed, and the reasons if the action is not possible
     */
    EasyRepositoryOperationPlanData getPlan(String repositoryCode, EasyEventTypeEnum type, Set<String> excludedExtensions);

    /**
     * Checks an extension and starts its installation. Without the check, the reason would only be in the logs of the event.
     *
     * @param repositoryCode the code of the repository
     * @param extensionId    the id of the extension
     * @param configuration  the settings, null or empty to keep those of the last installation
     * @return the id of the event
     * @throws EasyCoreException if the installation can't be started
     */
    String installExtension(String repositoryCode, String extensionId, Map<String, Object> configuration) throws EasyCoreException;

    /**
     * Installs an extension as {@link #installExtension(String, String, Map)} does, and keeps some stored settings. So a user can change
     * the other settings without the secret ones, which are not shown.
     *
     * @param repositoryCode the code of the repository
     * @param extensionId    the id of the extension
     * @param configuration  the settings, null or empty to keep those of the last installation
     * @param keptSettings   the names of the settings that keep their stored value. The name of a setting in another one is <code>outer.inner</code>
     * @return the id of the event
     * @throws EasyCoreException if the installation can't be started
     */
    String installExtension(String repositoryCode, String extensionId, Map<String, Object> configuration, Set<String> keptSettings) throws EasyCoreException;

    /**
     * Shows what a reload or an uninstallation of one extension would do, without doing it.
     *
     * @param repositoryCode the code of the repository
     * @param extensionId    the id of the extension
     * @param type           the action, a reload or an uninstallation
     * @return the other extensions that matter for it, the nodes and scripts, and the reasons if the action is not possible
     */
    EasyExtensionOperationPlanData getExtensionPlan(String repositoryCode, String extensionId, EasyEventTypeEnum type);

    /**
     * Checks an extension and starts its uninstallation. Without the check, the reason would only be in the logs of the event.
     *
     * @param repositoryCode the code of the repository
     * @param extensionId    the id of the extension
     * @return the id of the event
     * @throws EasyCoreException if the uninstallation can't be started
     */
    String uninstallExtension(String repositoryCode, String extensionId) throws EasyCoreException;
}
