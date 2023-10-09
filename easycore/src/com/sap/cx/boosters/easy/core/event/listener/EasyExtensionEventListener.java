/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.logger.EasyEventLogger;
import com.sap.cx.boosters.easy.core.event.processor.EasyLocalEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

    private EasyEventLogger easyEventLogger;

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

        EasyEventModel easyEvent = getEvent(event.getEventId());
        String localEventCode = null;
        try {
            EasyLocalEventModel localEvent = easyLocalEventService.createEvent(easyEvent);
            localEventCode = localEvent.getCode();
            LOG.info("Processing local event '{}' ", localEventCode);
            easyLocalEventProcessor.process(localEvent);
            LOG.info("Processed local event '{}' ", localEventCode);
        } catch (final Exception ex) {
            LOG.error("Error occurred while executing easy extension event listener!", ex);
            if (null != localEventCode) {
                easyEventLogger.logStart(localEventCode, EasyEventTask.GENERIC);
                easyEventLogger.logError(localEventCode, EasyEventTask.GENERIC, ex);
            }
        }
        LOG.info("Processed event '{}' ", event.getEventId());
    }


    private EasyEventModel getEvent(String eventId) {
        List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, eventId));
        ServicesUtil.validateIfSingleResult(events, String.format("No easy event found with id '%s'.", eventId), String.format("More than one events found with id '%s'.", eventId));
        return events.get(0);
    }

    public void setEasyEventGenericDao(GenericDao<EasyEventModel> easyEventGenericDao) {
        this.easyEventGenericDao = easyEventGenericDao;
    }


    public void setEasyEventLogger(EasyEventLogger easyEventLogger) {
        this.easyEventLogger = easyEventLogger;
    }

    public void setEasyLocalEventService(EasyLocalEventService easyLocalEventService) {
        this.easyLocalEventService = easyLocalEventService;
    }

    public void setEasyLocalEventProcessor(EasyLocalEventProcessor easyLocalEventProcessor) {
        this.easyLocalEventProcessor = easyLocalEventProcessor;
    }
}
