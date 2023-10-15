package com.sap.cx.boosters.easy.core.event.service.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.configurer.EasyEventConfigurer;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.core.locking.ItemLockedForProcessingException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.CollectionUtils;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static de.hybris.platform.servicelayer.util.ServicesUtil.*;

public class DefaultEasyEventService implements EasyEventService {

    private ModelService modelService;

    private EasyEventConfigurer easyEventConfigurer;

    private GenericDao<EasyEventModel> easyEventGenericDao;

    /**
     * finds the latest easy event for the extension
     *
     * @param extension the easy extension
     * @return the latest event for the extension
     */
    @Override
    public EasyEventModel getLatestEventForExtension(EasyExtensionModel extension) {
        validateParameterNotNull(extension, "extension can not be null");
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
        return events.get(0);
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
        validateParameterNotNull(extension, "extension can not be null");
        validateParameterNotNull(type, "event type can not be null");
        return this.createEvent(extension.getRepository(), extension, type, false);
    }

    private EasyEventModel createStartupEvent(EasyExtensionModel extension) {
        validateParameterNotNull(extension, "extension can not be null");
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

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyEventConfigurer(EasyEventConfigurer easyEventConfigurer) {
        this.easyEventConfigurer = easyEventConfigurer;
    }

    public void setEasyEventGenericDao(GenericDao<EasyEventModel> easyEventGenericDao) {
        this.easyEventGenericDao = easyEventGenericDao;
    }
}
