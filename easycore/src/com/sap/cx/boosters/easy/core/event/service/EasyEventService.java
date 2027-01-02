package com.sap.cx.boosters.easy.core.event.service;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;

import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperations;

import java.util.List;

public interface EasyEventService {

    EasyEventModel getLatestEventForExtension(EasyExtensionModel extension);

    EasyEventModel getLatestEventForRepository(EasyRepositoryModel repository);

    /**
     * @param repository the repository
     * @return the event of its last update from the source, or null. Actions for all extensions are not such an update
     */
    EasyEventModel getLatestUpdateEvent(EasyRepositoryModel repository);

    EasyEventModel getEventForCode(String code);

    EasyEventModel updateMasterNodeInfo(EasyEventModel event);

    EasyEventModel createEvent(EasyRepositoryModel repository, EasyEventTypeEnum type);

    EasyEventModel createEvent(EasyExtensionModel extension, EasyEventTypeEnum type);

    /**
     * Creates the event for an action with all extensions of a repository.
     *
     * @param repository   the repository
     * @param type         one of the types in {@link EasyRepositoryOperations#TYPES}
     * @param extensionIds the extensions to process, in this order
     * @return the event
     */
    EasyEventModel createRepositoryOperationEvent(EasyRepositoryModel repository, EasyEventTypeEnum type, List<String> extensionIds);

    /**
     * Creates the event of one extension within an action with all extensions of its repository.
     *
     * @param extension       the extension
     * @param type            type of the event
     * @param repositoryEvent the running event of the repository
     * @return the event
     */
    EasyEventModel createEvent(EasyExtensionModel extension, EasyEventTypeEnum type, EasyEventModel repositoryEvent);

    /**
     * Checks the stored installation configuration of an extension.
     *
     * @param extension the extension
     * @throws IllegalArgumentException if the extension needs a configuration, and it is missing or not valid
     */
    void validateConfiguration(EasyExtensionModel extension);

    List<EasyEventModel> createStartupEvents(List<EasyExtensionModel> extensions);

    EasyEventModel getLatestEvent(String repositoryCode, String extensionId);

    int getCompletionProgress(EasyEventModel source);

    List<EasyLocalEventLogData> getLatestNodeStatusForExtension(String repositoryCode, String extensionId);
}
