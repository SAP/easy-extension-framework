/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.populator;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperations;
import de.hybris.platform.converters.Converters;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import org.apache.commons.collections4.CollectionUtils;

import java.util.Collections;

/**
 * This populator populates the {@link EasyRepository} attributes from {@link EasyRepositoryModel}
 */
public class EasyRepositoryModelToDomainPopulator implements Populator<EasyRepositoryModel, EasyRepository> {

    private Converter<EasyExtensionModel, EasyExtension> easyExtensionModelToDomainConverter;

    private EasyEventService easyEventService;

    @Override
    public void populate(final EasyRepositoryModel model, final EasyRepository domain) throws ConversionException {
        domain.setCode(model.getCode());
        domain.setName(model.getName());
        domain.setLocation(model.getLocation());
        domain.setValidated(model.getValidated());
        domain.setSystem(model instanceof EasySystemGitRepositoryModel);
        domain.setBulkOperationsEnabled(Boolean.TRUE.equals(model.getBulkOperationsEnabled()));
        final EasyEventModel lastUpdate = easyEventService.getLatestUpdateEvent(model);
        if (null != lastUpdate) {
            domain.setLastUpdateEventId(lastUpdate.getCode());
            domain.setLastUpdateStatus(lastUpdate.getStatus().getCode());
            domain.setLastUpdateTime(lastUpdate.getStart());
        }
        if (domain.isBulkOperationsEnabled()) {
            final EasyEventModel latestEvent = easyEventService.getLatestEventForRepository(model);
            if (null != latestEvent && EasyRepositoryOperations.isRepositoryOperation(latestEvent.getType()) && latestEvent.getStatus() == EasyEventStatusType.RUNNING) {
                domain.setRunningEventId(latestEvent.getCode());
            }
        }
        if (CollectionUtils.isNotEmpty(model.getExtensions())) {
            domain.setExtensions(Converters.convertAll(model.getExtensions(), easyExtensionModelToDomainConverter));
        }else {
            domain.setExtensions(Collections.emptyList());
        }
    }

    /**
     * Sets easy extension model to domain converter.
     *
     * @param easyExtensionModelToDomainConverter the easy extension model to domain converter
     */
    public void setEasyExtensionModelToDomainConverter(final Converter<EasyExtensionModel, EasyExtension> easyExtensionModelToDomainConverter) {
        this.easyExtensionModelToDomainConverter = easyExtensionModelToDomainConverter;
    }

    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }
}
