package com.sap.cx.boosters.easy.core.event.service.impl;

import com.sap.cx.boosters.easy.core.event.configurer.EasyLocalEventConfigurer;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;

import java.util.Date;
import java.util.List;
import java.util.Map;

import static de.hybris.platform.servicelayer.util.ServicesUtil.*;

public class DefaultEasyLocalEventService implements EasyLocalEventService {

    private ModelService modelService;

    private EasyLocalEventConfigurer easyLocalEventConfigurer;

    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    /**
     * Gets the local event for code
     *
     * @param code the local event code
     * @return the local event for code
     */
    @Override
    public EasyLocalEventModel getEventForCode(final String code) {
        validateParameterNotNullStandardMessage(EasyLocalEventModel.CODE, code);
        final List<EasyLocalEventModel> events = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, code));
        validateIfSingleResult(events, EasyLocalEventModel.class, EasyLocalEventModel.CODE, code);
        return events.get(0);
    }

    /**
     * Creates the local event for the global event
     *
     * @param globalEvent the global event
     * @return the new local event for global event
     */
    @Override
    public EasyLocalEventModel createEvent(final EasyEventModel globalEvent) {
        validateParameterNotNull(globalEvent, "global event can not be null");
        modelService.refresh(globalEvent);
        final EasyLocalEventModel localEvent = modelService.create(EasyLocalEventModel.class);
        localEvent.setGlobalEvent(globalEvent);
        localEvent.setStart(new Date());
        easyLocalEventConfigurer.configure(localEvent);
        modelService.save(localEvent);
        modelService.refresh(localEvent);
        return localEvent;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyLocalEventConfigurer(final EasyLocalEventConfigurer easyLocalEventConfigurer) {
        this.easyLocalEventConfigurer = easyLocalEventConfigurer;
    }

    public void setEasyLocalEventGenericDao(final GenericDao<EasyLocalEventModel> easyLocalEventGenericDao) {
        this.easyLocalEventGenericDao = easyLocalEventGenericDao;
    }
}
