package com.sap.cx.boosters.easy.core.event.service.impl;

import com.sap.cx.boosters.easy.core.event.configurer.EasyLocalEventConfigurer;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.ModelService;

import java.util.Date;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

public class DefaultEasyLocalEventService implements EasyLocalEventService {

    private ModelService modelService;

    private EasyLocalEventConfigurer easyLocalEventConfigurer;

    /**
     * Creates the local event for the global event
     *
     * @param globalEvent the global event
     * @return the new local event for global event
     */
    @Override
    public EasyLocalEventModel createEvent(EasyEventModel globalEvent) {
        validateParameterNotNull(globalEvent, "global event can not be null");
        EasyLocalEventModel localEvent = modelService.create(EasyLocalEventModel.class);
        localEvent.setGlobalEvent(globalEvent);
        localEvent.setStart(new Date());
        easyLocalEventConfigurer.configure(localEvent);
        modelService.save(localEvent);
        return localEvent;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyLocalEventConfigurer(EasyLocalEventConfigurer easyLocalEventConfigurer) {
        this.easyLocalEventConfigurer = easyLocalEventConfigurer;
    }
}
