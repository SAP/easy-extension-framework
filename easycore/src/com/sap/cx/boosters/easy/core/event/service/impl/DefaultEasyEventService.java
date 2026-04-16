package com.sap.cx.boosters.easy.core.event.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.configurer.EasyEventConfigurer;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.core.locking.ItemLockedForProcessingException;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

import static de.hybris.platform.servicelayer.util.ServicesUtil.*;

public class DefaultEasyEventService implements EasyEventService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyEventService.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String EXTENSION_CAN_NOT_BE_NULL = "extension can not be null";

    private ModelService modelService;

    private EasyEventConfigurer easyEventConfigurer;

    private GenericDao<EasyEventModel> easyEventGenericDao;

    private EasyExtensionService easyExtensionService;

    private ClusterService clusterService;

    /**
     * finds the latest easy event for the extension
     *
     * @param extension the easy extension
     * @return the latest event for the extension
     */
    @Override
    public EasyEventModel getLatestEventForExtension(EasyExtensionModel extension) {
        validateParameterNotNull(extension, EXTENSION_CAN_NOT_BE_NULL);
        Collection<EasyEventModel> events = extension.getEvents();
        if (CollectionUtils.isEmpty(events)) {
            return null;
        } else {
            return events.stream().max(Comparator.comparing(EasyEventModel::getStart)).orElse(null);
        }
    }

    /**
     * finds the latest easy event for the repository
     *
     * @param repository the easy repository
     * @return the latest event for the repository
     */
    @Override
    public EasyEventModel getLatestEventForRepository(EasyRepositoryModel repository) {
        validateParameterNotNull(repository, "repository can not be null");
        Collection<EasyEventModel> events = repository.getEvents();
        if (CollectionUtils.isEmpty(events)) {
            return null;
        } else {
            return events.stream().filter(event -> null == event.getExtension()).max(Comparator.comparing(EasyEventModel::getStart)).orElse(null);
        }
    }

    /**
     * Gets the easy event for event code
     *
     * @param code the event code
     * @return the event
     */
    @Override
    public EasyEventModel getEventForCode(String code) {
        validateParameterNotNullStandardMessage(EasyEventModel.CODE, code);
        List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, code));
        validateIfSingleResult(events, EasyEventModel.class, EasyEventModel.CODE, code);
        return events.getFirst();
    }

    @Override
    public EasyEventModel updateMasterNodeInfo(EasyEventModel event) {
        easyEventConfigurer.updateMasterNodeInfo(event);
        if (clusterService.isClusteringEnabled() && CollectionUtils.containsAny(clusterService.getClusterGroups(), event.getMasterNodeType())) {
            event.setMasterNodeId(String.valueOf(clusterService.getClusterId()));
        }
        modelService.save(event);
        modelService.refresh(event);
        return event;
    }

    /**
     * creates a new easy event instance
     *
     * @param repository the easy repository instance
     * @param type       type of the easy event
     * @return the new easy event created based in the parameters
     */
    @Override
    public EasyEventModel createEvent(EasyRepositoryModel repository, EasyEventTypeEnum type) {
        validateParameterNotNull(repository, "repository can not be null");
        validateParameterNotNull(type, "event type can not be null");

        return this.createEvent(repository, null, type, false);
    }

    /**
     * creates a new easy event instance
     *
     * @param extension the easy extension instance
     * @param type      type of the easy event
     * @return the new easy event created based in the parameters
     */
    @Override
    public EasyEventModel createEvent(EasyExtensionModel extension, EasyEventTypeEnum type) {
        validateParameterNotNull(extension, EXTENSION_CAN_NOT_BE_NULL);
        validateParameterNotNull(type, "event type can not be null");
        if (type == EasyEventTypeEnum.INSTALL_EXTENSION) {
            this.validateConfiguration(extension);
        }
        return this.createEvent(extension.getRepository(), extension, type, false);
    }

    private void validateConfiguration(EasyExtensionModel extension) {
        if (StringUtils.isNotEmpty(extension.getConfigurationSchema())) {
            if (StringUtils.isEmpty(extension.getConfiguration())) {
                throw new IllegalArgumentException("Install configurations are required for this extension");
            } else {
                try {
                    JsonNode schemaNode = OBJECT_MAPPER.readTree(extension.getConfigurationSchema());

                    JsonSchemaFactory schemaFactory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);

                    JsonSchema schema = schemaFactory.getSchema(schemaNode);

                    JsonNode configNode = OBJECT_MAPPER.readTree(extension.getConfiguration());

                    Set<ValidationMessage> validationResult = schema.validate(configNode);

                    if (!validationResult.isEmpty()) {
                        validationResult.stream().map(msg -> String.format("[Validation Error]: %s", msg)).forEach(LOG::error);
                        throw new IllegalArgumentException("Invalid install configuration. ");
                    }

                } catch (JsonProcessingException e) {
                    throw new IllegalArgumentException("Failed to validate install configurations.", e);
                }
            }
        }

    }

    private EasyEventModel createStartupEvent(EasyExtensionModel extension) {
        validateParameterNotNull(extension, EXTENSION_CAN_NOT_BE_NULL);
        return this.createEvent(extension.getRepository(), extension, EasyEventTypeEnum.REINSTALL_EXTENSION, true);
    }

    /**
     * creates new easy events for startup
     *
     * @param extensions the easy extensions
     * @return the list of events for startup
     */
    @Override
    public List<EasyEventModel> createStartupEvents(List<EasyExtensionModel> extensions) {
        return extensions.stream().map(this::createStartupEvent).toList();
    }

    /**
     * creates a new easy event instance
     *
     * @param repository the easy repository instance
     * @param extension  the easy extension instance
     * @param type       type of the easy event
     * @return the new easy event created based in the parameters
     */
    private EasyEventModel createEvent(EasyRepositoryModel repository, EasyExtensionModel extension, EasyEventTypeEnum type, boolean startup) {
        if (!startup) {
            this.checkForExistingRunningEvents(repository, extension);
        }

        EasyEventModel easyEvent = modelService.create(EasyEventModel.class);
        easyEvent.setRepository(repository);
        easyEvent.setType(type);
        easyEvent.setStartup(startup);
        if (null != extension) {
            easyEvent.setExtension(extension);
        }
        easyEventConfigurer.configure(easyEvent);
        modelService.save(easyEvent);

        return easyEvent;
    }

    private void checkForExistingRunningEvents(EasyRepositoryModel repository, EasyExtensionModel extension) {
        EasyEventModel latestEventForRepository = this.getLatestEventForRepository(repository);
        if (null != latestEventForRepository && latestEventForRepository.getStatus() == EasyEventStatusType.RUNNING) {
            throw new ItemLockedForProcessingException("An existing repository event is already running. Please try after some time.");
        }
        if (null != extension) {
            EasyEventModel latestEventForExtension = this.getLatestEventForExtension(extension);
            if (null != latestEventForExtension && latestEventForExtension.getStatus() == EasyEventStatusType.RUNNING) {
                throw new ItemLockedForProcessingException("An existing extension event is already running. Please try after some time.");
            }
        }
    }

    @Override
    public EasyEventModel getLatestEvent(String repositoryCode, String extensionId) {
        EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
        return this.getLatestEventForExtension(extension);
    }

    @Override
    public int getCompletionProgress(EasyEventModel source) {
        if (source.getStatus() == EasyEventStatusType.SUCCESS) {
            // 1. if the event status is success then the progress is 100%
            return 100;
        } else if (CollectionUtils.isEmpty(source.getLocalEvents())) {
            // 2. If there is no local event created yet, then the progress is 0 (zero)
            return 0;
        } else {
            // 3. Calculate progress for other statuses of the event
            if (BooleanUtils.isTrue(source.getStartup())) {
                // 3.1 for startup events there exists only one local event, so the status should be same as of the only local event
                return this.getStatusForLocalExtensionEvent(source.getLocalEvents().iterator().next());
            } else if (source.getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
                // 3.2 for repository event there exists only one local event, so the status should be same as of the only local event
                return this.getStatusForLocalRepositoryEvent(source.getLocalEvents().iterator().next());

            } else {
                // 3.3 for extension events the status should be the average of all the local events created at the time of main event creation
                return source.getLocalEvents().stream().mapToInt(this::getStatusForLocalExtensionEvent).sum() / source.getClusterSizeOnEventCreation();
            }
        }
    }

    private int getStatusForLocalExtensionEvent(EasyLocalEventModel localEvent) {
        if (localEvent.getStatus() == EasyEventStatusType.SUCCESS) {
            // if local event status is success then the progress is 100%
            return 100;
        } else if (CollectionUtils.isEmpty(localEvent.getTasks())) {
            // if there are no tasks for the local event yet then there is no progress on the event [Zero (0) progress]
            return 0;
        } else {
            // consider validation as an additional task
            return 100 * ((int) localEvent.getTasks().stream().filter(task -> task.getStatus() == EasyEventStatusType.SUCCESS).count() + 1) / (localEvent.getTasks().size() + 1);
        }
    }

    private int getStatusForLocalRepositoryEvent(EasyLocalEventModel localEvent) {
        if (localEvent.getStatus() == EasyEventStatusType.SUCCESS) {
            return 100;
        } else {
            return 0;
        }
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyEventConfigurer(EasyEventConfigurer easyEventConfigurer) {
        this.easyEventConfigurer = easyEventConfigurer;
    }

    public void setEasyEventGenericDao(GenericDao<EasyEventModel> easyEventGenericDao) {
        this.easyEventGenericDao = easyEventGenericDao;
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }
}
