/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.handler;

import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.lang3.BooleanUtils;

/**
 * The type Easy event log status attribute handler.
 */
public class EasyRepositoryChecksumHashAttributeHandler implements DynamicAttributeHandler<String, EasyRepositoryModel> {

    private EasyRepositoryService easyRepositoryService;

    @Override
    public String get(final EasyRepositoryModel model) {
        if (BooleanUtils.isTrue(model.getValidated())) {
            return easyRepositoryService.getRepositoryProvider(model.getItemtype()).calculateRepositoryHash(model);
        }
        return null;
    }

    @Override
    public void set(final EasyRepositoryModel model, final String value) {
        throw new UnsupportedOperationException("Checksum hash is not writable ...");
    }

    public void setEasyRepositoryService(final EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }
}
