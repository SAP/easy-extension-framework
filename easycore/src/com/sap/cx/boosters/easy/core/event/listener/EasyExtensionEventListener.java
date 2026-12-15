/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.processor.EasyLocalEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;
import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Map;


/**
 * The implementation class to listen to the {@link EasyExtensionEvent} and perform the respective task
 */
public class EasyExtensionEventListener extends AbstractEventListener<EasyExtensionEvent> {

    /**
     * The Logger constant for {@link EasyExtensionEventListener}
     */
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private GenericDao<EasyEventModel> easyEventGenericDao;

    private EasyLogger easyLogger;

    private EasyLocalEventProcessor easyLocalEventProcessor;

    private EasyLocalEventService easyLocalEventService;

    /**
     * listens the {@link EasyExtensionEvent} and processes the event to perform one of the following tasks:
     * <ul>
     *     <li>update the repository from the remote location</li>
     *     <li>install/update an extension</li>
     *     <li>uninstall an extension</li>
     * </ul>
     *
     * @param event the event to be processed
     */
    @Override
    protected void onEvent(final EasyExtensionEvent event) {
        LOG.info("Processing event '{}' ", event.getEventId());

        final EasyEventModel easyEvent = getEvent(event.getEventId());

        final EasyLocalEventModel localEvent = easyLocalEventService.createEvent(easyEvent);
        try {
            LOG.info("Processing local event '{}' ", localEvent.getCode());
            easyLocalEventProcessor.process(localEvent);
            LOG.info("Processed local event '{}' ", localEvent.getCode());
        } catch (ValidationException exception) {
            LOG.error("Error occurred while processing event!", exception);
            this.logError(localEvent, EasyExtensionTaskType.VALIDATION, exception);
        } catch (Exception exception) {
            LOG.error("Error occurred while processing event!", exception);
            this.logError(localEvent, EasyExtensionTaskType.GENERIC, exception);
        }
        LOG.info("Processed event '{}' ", event.getEventId());
    }

    private void logError(final EasyLocalEventModel localEvent, final EasyExtensionTaskType taskType, final Throwable exception) {
        if (null != localEvent.getCode()) {
            easyLogger.logStart(localEvent, taskType);
            easyLogger.logError(localEvent, taskType, exception);
            easyLogger.logEnd(localEvent, taskType);
        }
    }

    private EasyEventModel getEvent(final String eventId) {
        final List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, eventId));
        ServicesUtil.validateIfSingleResult(events, String.format("No easy event found with id '%s'.", eventId), String.format("More than one events found with id '%s'.", eventId));
        return events.getFirst();
    }

    public void setEasyEventGenericDao(final GenericDao<EasyEventModel> easyEventGenericDao) {
        this.easyEventGenericDao = easyEventGenericDao;
    }


    public void setEasyLogger(final EasyLogger easyLogger) {
        this.easyLogger = easyLogger;
    }

    public void setEasyLocalEventService(final EasyLocalEventService easyLocalEventService) {
        this.easyLocalEventService = easyLocalEventService;
    }

    public void setEasyLocalEventProcessor(final EasyLocalEventProcessor easyLocalEventProcessor) {
        this.easyLocalEventProcessor = easyLocalEventProcessor;
    }
}
