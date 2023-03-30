/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.handler;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.lang3.BooleanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The type Easy event log status attribute handler.
 */
public class EasyRepositoryChecksumHashAttributeHandler implements DynamicAttributeHandler<String, EasyRepositoryModel> {
    private static final Logger LOG = LoggerFactory.getLogger(EasyRepositoryChecksumHashAttributeHandler.class);

    private EasyRepositoryService easyRepositoryService;

    @Override
    public String get(EasyRepositoryModel model) {
        if (BooleanUtils.isTrue(model.getValidated())) {
            try {
                return easyRepositoryService.getRepositoryProvider(model.getItemtype()).calculateRepositoryHash(model);
            } catch (EasyCoreException exception) {
                LOG.error("Error occurred while getting checksum for the repository ", exception);
            }
        }
        return null;
    }

    @Override
    public void set(EasyRepositoryModel model, String value) {
        throw new UnsupportedOperationException("Checksum hash is not writable ...");
    }

    public void setEasyRepositoryService(EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }
}
