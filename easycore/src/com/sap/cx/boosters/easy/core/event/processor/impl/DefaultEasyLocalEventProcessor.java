package com.sap.cx.boosters.easy.core.event.processor.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.processor.EasyLocalEventProcessor;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DefaultEasyLocalEventProcessor implements EasyLocalEventProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyLocalEventProcessor.class);

    private EasyRepositoryService easyRepositoryService;

    private EasyExtensionService easyExtensionService;

    /**
     * @param event the local event
     */
    @Override
    public void process(EasyLocalEventModel event) throws EasyCoreException {
        try {
            if (event.getGlobalEvent().getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
                easyRepositoryService.updateRepository(event.getGlobalEvent().getRepository(), event.getCode(), true);
            } else if (event.getGlobalEvent().getType() == EasyEventTypeEnum.INSTALL_EXTENSION || event.getGlobalEvent().getType() == EasyEventTypeEnum.REINSTALL_EXTENSION) {
                easyExtensionService.installExtension(event.getGlobalEvent().getRepository().getCode(), event.getGlobalEvent().getExtension().getId(), new ObjectMapper().readValue(event.getParameters(), EasyExtensionActionParameters.class));
            } else if (event.getGlobalEvent().getType() == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
                easyExtensionService.uninstallExtension(event.getGlobalEvent().getRepository().getCode(), event.getGlobalEvent().getExtension().getId(), new ObjectMapper().readValue(event.getParameters(), EasyExtensionActionParameters.class));
            } else {
                LOG.error("Cannot recognize the Easy Extension Event '{}'", event);
                throw new UnsupportedOperationException("Unknown event");
            }
        } catch (JsonProcessingException exception) {
            throw new EasyCoreException("Unable to process parameters!", exception);
        }
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyRepositoryService(EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }
}
