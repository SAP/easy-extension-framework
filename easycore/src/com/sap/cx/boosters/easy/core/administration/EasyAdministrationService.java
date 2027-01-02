/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.administration;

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
}
