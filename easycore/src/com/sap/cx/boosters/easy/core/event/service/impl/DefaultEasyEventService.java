package com.sap.cx.boosters.easy.core.event.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import com.sap.cx.boosters.easy.core.configuration.service.EasyConfigurationSchemaService;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.configurer.EasyEventConfigurer;
import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperations;
import de.hybris.platform.core.locking.ItemLockedForProcessingException;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static de.hybris.platform.servicelayer.util.ServicesUtil.*;

public class DefaultEasyEventService implements EasyEventService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyEventService.class);

    private final ConcurrentHashMap<String, Object> inFlightLocks = new ConcurrentHashMap<>();

    private static final String EXTENSION_CAN_NOT_BE_NULL = "extension can not be null";

    private ModelService modelService;

    private EasyEventConfigurer easyEventConfigurer;

    private GenericDao<EasyEventModel> easyEventGenericDao;

    private EasyExtensionService easyExtensionService;

    private ClusterService clusterService;

    private EasyConfigurationSchemaService easyConfigurationSchemaService;

    /**
     * finds the latest easy event for the extension
     *
     * @param extension the easy extension
     * @return the latest event for the extension
     */
    @Override
    public EasyEventModel getLatestEventForExtension(final EasyExtensionModel extension) {
        validateParameterNotNull(extension, EXTENSION_CAN_NOT_BE_NULL);
        final Collection<EasyEventModel> events = extension.getEvents();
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
    public EasyEventModel getLatestEventForRepository(final EasyRepositoryModel repository) {
        validateParameterNotNull(repository, "repository can not be null");
        final Collection<EasyEventModel> events = repository.getEvents();
        if (CollectionUtils.isEmpty(events)) {
            return null;
        } else {
            return events.stream().filter(event -> null == event.getExtension()).max(Comparator.comparing(EasyEventModel::getStart)).orElse(null);
        }
    }

    @Override
    public EasyEventModel getLatestUpdateEvent(final EasyRepositoryModel repository) {
        validateParameterNotNull(repository, "repository can not be null");
        return CollectionUtils.emptyIfNull(repository.getEvents()).stream().filter(event -> event.getType() == EasyEventTypeEnum.UPDATE_REPOSITORY)
                .max(Comparator.comparing(EasyEventModel::getStart)).orElse(null);
    }

    /**
     * Gets the easy event for event code
     *
     * @param code the event code
     * @return the event
     */
    @Override
    public EasyEventModel getEventForCode(final String code) {
        validateParameterNotNullStandardMessage(EasyEventModel.CODE, code);
        final List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, code));
        validateIfSingleResult(events, EasyEventModel.class, EasyEventModel.CODE, code);
        return events.getFirst();
    }

    @Override
    public EasyEventModel updateMasterNodeInfo(final EasyEventModel event) {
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
    public EasyEventModel createEvent(final EasyRepositoryModel repository, final EasyEventTypeEnum type) {
        validateParameterNotNull(repository, "repository can not be null");
        validateParameterNotNull(type, "event type can not be null");

        return this.createEvent(repository, null, type, false, null, null);
    }

    /**
     * creates a new easy event instance
     *
     * @param extension the easy extension instance
     * @param type      type of the easy event
     * @return the new easy event created based in the parameters
     */
    @Override
    public EasyEventModel createEvent(final EasyExtensionModel extension, final EasyEventTypeEnum type) {
        return this.createEvent(extension, type, null);
    }

    @Override
    public EasyEventModel createEvent(final EasyExtensionModel extension, final EasyEventTypeEnum type, final EasyEventModel repositoryEvent) {
        validateParameterNotNull(extension, EXTENSION_CAN_NOT_BE_NULL);
        validateParameterNotNull(type, "event type can not be null");
        if (type == EasyEventTypeEnum.INSTALL_EXTENSION) {
            this.validateConfiguration(extension);
        }
        // Checked only here: while the event runs, the first node that is done sets the flag for all nodes
        if (type == EasyEventTypeEnum.UNINSTALL_EXTENSION && !BooleanUtils.isTrue(extension.getInstalled())
                && !(extension.getRepository() instanceof EasyLocalRepositoryModel)) {
            throw new IllegalArgumentException("Extension '" + extension.getId() + "' is not installed.");
        }
        return this.createEvent(extension.getRepository(), extension, type, false, repositoryEvent, null);
    }

    @Override
    public EasyEventModel createRepositoryOperationEvent(final EasyRepositoryModel repository, final EasyEventTypeEnum type, final List<String> extensionIds) {
        validateParameterNotNull(repository, "repository can not be null");
        validateParameterNotNull(extensionIds, "extension ids can not be null");
        if (!EasyRepositoryOperations.isRepositoryOperation(type)) {
            throw new IllegalArgumentException("Event type '" + type + "' is not for all extensions of a repository.");
        }
        return this.createEvent(repository, null, type, false, null, extensionIds);
    }

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public void validateConfiguration(final EasyExtensionModel extension) {
        if (StringUtils.isNotEmpty(extension.getConfigurationSchema())) {
            if (StringUtils.isEmpty(extension.getConfiguration())) {
                throw new IllegalArgumentException("Install configurations are required for this extension");
            } else {
                try {
                    final JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
                    final JsonNode schemaNode = OBJECT_MAPPER.valueToTree(easyConfigurationSchemaService.getResolvedSchema(extension));
                    final JsonSchema schema = factory.getSchema(schemaNode);

                    final JsonNode configurationNode = OBJECT_MAPPER.readTree(extension.getConfiguration());
                    final Set<ValidationMessage> validationResult = schema.validate(configurationNode);

                    if (!validationResult.isEmpty()) {
                        validationResult.stream().map(msg -> String.format("[Validation Error]: %s", msg)).forEach(LOG::error);
                        throw new IllegalArgumentException("Invalid install configuration: "
                                + validationResult.stream().map(ValidationMessage::getMessage).sorted().collect(Collectors.joining("; ")));
                    }
                } catch (IOException exception) {
                    throw new IllegalArgumentException("Failed to parse configuration or schema JSON.", exception);
                }
            }
        }

    }

    private EasyEventModel createStartupEvent(final EasyExtensionModel extension) {
        validateParameterNotNull(extension, EXTENSION_CAN_NOT_BE_NULL);
        return this.createEvent(extension.getRepository(), extension, EasyEventTypeEnum.REINSTALL_EXTENSION, true, null, null);
    }

    /**
     * creates new easy events for startup
     *
     * @param extensions the easy extensions
     * @return the list of events for startup
     */
    @Override
    public List<EasyEventModel> createStartupEvents(final List<EasyExtensionModel> extensions) {
        final List<EasyEventModel> events = new ArrayList<>();
        for (final EasyExtensionModel extension : extensions) {
            try {
                events.add(createStartupEvent(extension));
            } catch (Exception exception) {
                LOG.error("Failed to create startup event for extension '{}' — skipping.", extension.getId(), exception);
            }
        }
        return events;
    }

    /**
     * creates a new easy event instance
     *
     * @param repository      the easy repository instance
     * @param extension       the easy extension instance
     * @param type            type of the easy event
     * @param repositoryEvent the event for all extensions of the repository that this one belongs to, if any
     * @param extensionIds    the extensions that an event for all extensions of the repository processes
     * @return the new easy event created based in the parameters
     */
    private EasyEventModel createEvent(final EasyRepositoryModel repository, final EasyExtensionModel extension, final EasyEventTypeEnum type, final boolean startup,
            final EasyEventModel repositoryEvent, final List<String> extensionIds) {
        final String lockKey = repository.getCode() + ":" + (extension != null ? extension.getId() : "_repo");
        final Object lock = inFlightLocks.computeIfAbsent(lockKey, k -> new Object());
        final EasyEventModel easyEvent;
        try {
            synchronized (lock) {
                if (!startup) {
                    this.checkForExistingRunningEvents(repository, extension, repositoryEvent);
                    if (null != extensionIds) {
                        this.checkForRunningExtensionEvents(repository);
                    }
                }

                easyEvent = modelService.create(EasyEventModel.class);
                easyEvent.setRepository(repository);
                easyEvent.setType(type);
                easyEvent.setStartup(startup);
                if (null != extension) {
                    easyEvent.setExtension(extension);
                }
                easyEventConfigurer.configure(easyEvent);
                if (null != repositoryEvent) {
                    easyEvent.setRepositoryEvent(repositoryEvent);
                    // The thread that processes the event of the repository can have another user
                    easyEvent.setUser(repositoryEvent.getUser());
                }
                if (null != extensionIds) {
                    easyEvent.setPlannedExtensions(extensionIds);
                    // It runs on the master node only. The events of the extensions run on all nodes
                    easyEvent.setClusterSizeOnEventCreation(1);
                }
                modelService.save(easyEvent);
            }
        } finally {
            // Always remove the lock entry — including when checkForExistingRunningEvents throws —
            // so the map does not accumulate dead entries for extensions that only ever fail validation.
            // remove(key, value) uses identity comparison: safe if a concurrent thread already replaced it.
            inFlightLocks.remove(lockKey, lock);
        }
        return easyEvent;
    }

    private void checkForExistingRunningEvents(final EasyRepositoryModel repository, final EasyExtensionModel extension, final EasyEventModel repositoryEvent) {
        final EasyEventModel latestEventForRepository = this.getLatestEventForRepository(repository);
        // The events of the extensions run while the event of the repository that they belong to is running
        if (null != latestEventForRepository && !latestEventForRepository.equals(repositoryEvent) && latestEventForRepository.getStatus() == EasyEventStatusType.RUNNING) {
            throw new ItemLockedForProcessingException("An existing repository event is already running. Please try after some time.");
        }
        if (null != extension) {
            final EasyEventModel latestEventForExtension = this.getLatestEventForExtension(extension);
            if (null != latestEventForExtension && latestEventForExtension.getStatus() == EasyEventStatusType.RUNNING) {
                throw new ItemLockedForProcessingException("An existing extension event is already running. Please try after some time.");
            }
        }
    }

    private void checkForRunningExtensionEvents(final EasyRepositoryModel repository) {
        for (final EasyExtensionModel extension : CollectionUtils.emptyIfNull(repository.getExtensions())) {
            final EasyEventModel latestEvent = this.getLatestEventForExtension(extension);
            if (null != latestEvent && latestEvent.getStatus() == EasyEventStatusType.RUNNING) {
                throw new ItemLockedForProcessingException("An event of extension '" + extension.getId() + "' is already running. Please try after some time.");
            }
        }
    }

    @Override
    public EasyEventModel getLatestEvent(final String repositoryCode, final String extensionId) {
        final EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
        return this.getLatestEventForExtension(extension);
    }

    @Override
    public List<EasyLocalEventLogData> getLatestNodeStatusForExtension(final String repositoryCode, final String extensionId) {
        final EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
        final Collection<EasyEventModel> events = extension.getEvents();
        if (CollectionUtils.isEmpty(events)) {
            return Collections.emptyList();
        }
        final Map<String, EasyLocalEventModel> latestByNodeId = new LinkedHashMap<>();
        for (final EasyEventModel event : events) {
            final Collection<EasyLocalEventModel> localEvents = event.getLocalEvents();
            if (CollectionUtils.isEmpty(localEvents)) {
                continue;
            }
            for (final EasyLocalEventModel local : localEvents) {
                final String nodeId = local.getNodeId();
                final EasyLocalEventModel existing = latestByNodeId.get(nodeId);
                if (existing == null || local.getStart().after(existing.getStart())) {
                    latestByNodeId.put(nodeId, local);
                }
            }
        }
        return latestByNodeId.values().stream().map(this::toLocalEventLogData).toList();
    }

    private EasyLocalEventLogData toLocalEventLogData(final EasyLocalEventModel local) {
        final EasyLocalEventLogData data = new EasyLocalEventLogData();
        data.setLocalEventId(local.getCode());
        data.setNodeId(local.getNodeId());
        data.setNodeType(local.getNodeType());
        data.setNodeName(String.format("%s-%s", local.getNodeType(), local.getNodeId()));
        data.setStatus(local.getStatus().getCode());
        return data;
    }

    @Override
    public int getCompletionProgress(final EasyEventModel source) {
        if (source.getStatus() == EasyEventStatusType.SUCCESS) {
            // 1. if the event status is success then the progress is 100%
            return 100;
        } else if (EasyRepositoryOperations.isRepositoryOperation(source.getType())) {
            // The local event has no tasks, the work is done by the events of the extensions
            final long done = CollectionUtils.emptyIfNull(source.getExtensionEvents()).stream().filter(event -> event.getStatus() != EasyEventStatusType.RUNNING).count();
            return (int) Math.min(99, 100 * done / Math.max(1, CollectionUtils.size(CollectionUtils.emptyIfNull(source.getPlannedExtensions()))));
        } else if (CollectionUtils.isEmpty(source.getLocalEvents())) {
            // 2. If there is no local event created yet, then the progress is 0 (zero)
            return 0;
        } else {
            // 3. Calculate progress for other statuses of the event
            if (BooleanUtils.isTrue(source.getStartup())) {
                // 3.1 for startup events there exists only one local event, so the status should be same as of the only local event
                return this.getStatusForLocalExtensionEvent(source.getLocalEvents().iterator().next());
            } else {
                // 3.2 for other events the status should be the average of all the local events created at the time of main event creation.
                // The local event of a repository update has no tasks, so it counts when it has ended
                return source.getLocalEvents().stream().mapToInt(this::getStatusForLocalExtensionEvent).sum() / Math.max(source.getLocalEvents().size(), source.getClusterSizeOnEventCreation());
            }
        }
    }

    private int getStatusForLocalExtensionEvent(final EasyLocalEventModel localEvent) {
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

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyEventConfigurer(final EasyEventConfigurer easyEventConfigurer) {
        this.easyEventConfigurer = easyEventConfigurer;
    }

    public void setEasyEventGenericDao(final GenericDao<EasyEventModel> easyEventGenericDao) {
        this.easyEventGenericDao = easyEventGenericDao;
    }

    public void setEasyExtensionService(final EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setClusterService(final ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setEasyConfigurationSchemaService(final EasyConfigurationSchemaService easyConfigurationSchemaService) {
        this.easyConfigurationSchemaService = easyConfigurationSchemaService;
    }
}
