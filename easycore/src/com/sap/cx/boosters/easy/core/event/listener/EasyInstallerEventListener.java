/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.EasyInstallerEvent;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.processor.EasyLocalEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;
import java.lang.invoke.MethodHandles;


/**
 * The implementation class to listen to the {@link EasyInstallerEvent} and perform the respective task
 */
public class EasyInstallerEventListener extends AbstractEventListener<EasyInstallerEvent> {

    /**
     * The Logger constant for {@link EasyInstallerEventListener}
     */
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private EasyEventService easyEventService;

    private EasyLogger easyLogger;

    private EasyLocalEventProcessor easyLocalEventProcessor;

    private EasyEventProcessor easyEventProcessor;

    private EasyLocalEventService easyLocalEventService;

    /**
     * listens the {@link EasyInstallerEvent} and processes the event to perform one of the following tasks:
     * <ul>
     *     <li>update the repository from the remote location</li>
     *     <li>install/update an extension</li>
     *     <li>uninstall an extension</li>
     * </ul>
     *
     * @param event the event to be processed
     */
    @Override
    protected void onEvent(final EasyInstallerEvent event) {
        LOG.info("Processing installer event '{}' ", event.getEventId());

        EasyEventModel easyEvent = easyEventService.getEventForCode(event.getEventId());
        easyEvent = easyEventService.updateMasterNodeInfo(easyEvent);

        final EasyLocalEventModel localEvent = easyLocalEventService.createEvent(easyEvent);
        try {
            LOG.info("Processing local event '{}' on current node.", localEvent.getCode());
            easyLocalEventProcessor.process(localEvent);
            LOG.info("Processed local event '{}' on current node.", localEvent.getCode());
            LOG.info("Notifying remaining cluster nodes to process the easy event '{}'.", event.getEventId());
            easyEventProcessor.publishOnRemainingNodes(easyEvent);
            LOG.info("Notified remaining cluster nodes to process the easy event '{}'.", event.getEventId());
        } catch (ValidationException exception) {
            LOG.error("Error occurred while processing event!", exception);
            this.logError(localEvent, EasyExtensionTaskType.VALIDATION, exception);
        } catch (Exception exception) {
            LOG.error("Error occurred while processing event!", exception);
            this.logError(localEvent, EasyExtensionTaskType.GENERIC, exception);
        }
        LOG.info("Processed installer event '{}' ", event.getEventId());
    }

    private void logError(final EasyLocalEventModel localEvent, final EasyExtensionTaskType taskType, final Throwable exception) {
        if (null != localEvent.getCode()) {
            easyLogger.logStart(localEvent, taskType);
            easyLogger.logError(localEvent, taskType, exception);
            easyLogger.logEnd(localEvent, taskType);
        }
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

    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }

    public void setEasyEventProcessor(final EasyEventProcessor easyEventProcessor) {
        this.easyEventProcessor = easyEventProcessor;
    }
}
