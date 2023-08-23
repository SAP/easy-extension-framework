/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.logger.EasyEventLogger;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.LOCAL;


/**
 * The implementation class to listen to the {@link EasyExtensionEvent} and perform the respective task
 */
public class EasyExtensionEventListener extends AbstractEventListener<EasyExtensionEvent> {

    /**
     * The Logger constant for {@link EasyExtensionEventListener}
     */
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private EasyRepositoryService easyRepositoryService;

    private EasyExtensionService easyExtensionService;

    private GenericDao<EasyEventModel> easyEventGenericDao;

    private EventService eventService;

    private ClusterService clusterService;

    private ModelService modelService;

    private EasyEventLogger easyEventLogger;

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
        EasyLocalEventModel easyLocalEvent = modelService.create(EasyLocalEventModel.class);

        if (clusterService.isClusteringEnabled()) {
            easyLocalEvent.setNodeId(String.valueOf(clusterService.getClusterId()));
            easyLocalEvent.setNodeType(clusterService.getClusterGroups().iterator().next());
        } else {
            easyLocalEvent.setNodeId(String.valueOf(0));
            easyLocalEvent.setNodeType(LOCAL);
        }
        easyLocalEvent.setCode(String.format(EasyCoreConstants.LOCAL_EVENT_CODE_FORMAT, easyEvent.getCode(), easyLocalEvent.getNodeId()));
        easyLocalEvent.setGlobalEvent(easyEvent);
        easyLocalEvent.setStart(new Date());

        try {
            if (easyEvent.getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
                modelService.save(easyLocalEvent);
                easyRepositoryService.updateRepository(easyEvent.getRepository(), easyLocalEvent.getCode(), event.isLocalNodeOnly());
            } else if (easyEvent.getType() == EasyEventTypeEnum.INSTALL_EXTENSION) {
                EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                        .withInitScriptEnabled(true).withInitPropertiesEnabled(true)
                        .withLoadBeansEnabled(true).withLocalEventId(easyLocalEvent.getCode());
                updateParametersForImpExAndVersionUpdate(event, parameters);
                easyLocalEvent.setParameters(new ObjectMapper().writeValueAsString(parameters));
                modelService.save(easyLocalEvent);
                easyExtensionService.installExtension(easyEvent.getRepository().getCode(), easyEvent.getExtension().getId(), parameters);
            } else if (easyEvent.getType() == EasyEventTypeEnum.REINSTALL_EXTENSION) {
                EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                        .withInitScriptEnabled(true).withInitPropertiesEnabled(true).withReinstall(true)
                        .withLoadBeansEnabled(true).withLocalEventId(easyLocalEvent.getCode());
                easyLocalEvent.setParameters(new ObjectMapper().writeValueAsString(parameters));
                modelService.save(easyLocalEvent);
                easyExtensionService.installExtension(easyEvent.getRepository().getCode(), easyEvent.getExtension().getId(), parameters);
            } else if (easyEvent.getType() == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
                EasyExtensionActionParameters parameters =
                        EasyExtensionActionParameters.instance().withUninstall(true).withLocalEventId(easyLocalEvent.getCode());
                updateParametersForImpExAndVersionUpdate(event, parameters);
                easyLocalEvent.setParameters(new ObjectMapper().writeValueAsString(parameters));
                modelService.save(easyLocalEvent);
                easyExtensionService.uninstallExtension(easyEvent.getRepository().getCode(), easyEvent.getExtension().getId(), parameters);
            } else {
                LOG.error("Cannot recognize the Easy Extension Event '{}'", event);
                throw new UnsupportedOperationException("Unknown event");
            }
            if (clusterService.isClusteringEnabled() && event.isLocalNodeOnly()) {
                LOG.info("Dispatching event to other cluster nodes...");
                EasyExtensionEvent eventForOtherClusterNodes = new EasyExtensionEvent();
                eventForOtherClusterNodes.setEventId(event.getEventId());
                eventForOtherClusterNodes.setLocalNodeOnly(false);
                eventService.publishEvent(eventForOtherClusterNodes);
                LOG.info("Dispatched event event to other cluster nodes.");
            }
        } catch (final Exception ex) {
            LOG.error("Error occurred while executing easy extension event listener!", ex);
            easyEventLogger.logStart(easyLocalEvent.getCode(), EasyEventTask.GENERIC);
            easyEventLogger.logError(easyLocalEvent.getCode(), EasyEventTask.GENERIC, ex);
        }
        LOG.info("Processed event '{}' ", event.getEventId());
    }

    private void updateParametersForImpExAndVersionUpdate(EasyExtensionEvent event, EasyExtensionActionParameters parameters) {
        if (!event.isLocalNodeOnly()) {
            parameters.withInitImpexEnabled(false).withDisableVersionUpdate(true);
        } else {
            parameters.withInitImpexEnabled(true);
        }
    }

    private EasyEventModel getEvent(String eventId) {
        List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, eventId));
        ServicesUtil.validateIfSingleResult(events, String.format("No easy event found with id '%s'.", eventId), String.format("More than one events found with id '%s'.", eventId));
        return events.get(0);
    }

    public void setEventService(EventService eventService) {
        this.eventService = eventService;
    }

    public void setEasyRepositoryService(EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyEventGenericDao(GenericDao<EasyEventModel> easyEventGenericDao) {
        this.easyEventGenericDao = easyEventGenericDao;
    }

    @Override
    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
        super.setClusterService(clusterService);
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyEventLogger(EasyEventLogger easyEventLogger) {
        this.easyEventLogger = easyEventLogger;
    }
}
