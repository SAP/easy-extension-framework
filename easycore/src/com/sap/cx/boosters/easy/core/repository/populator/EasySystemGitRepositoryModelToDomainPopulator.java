/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.populator;

import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;

/**
 * Populates the {@link EasyRepository} domain with the {@link EasySystemGitRepositoryModel} specific {@code release}
 * attribute. The inherited {@code url}/{@code branch}/{@code login} are populated by
 * {@code EasyGitRepositoryModelToDomainPopulator} since the model extends {@code EasyGitRepositoryModel}.
 */
public class EasySystemGitRepositoryModelToDomainPopulator implements Populator<EasyRepositoryModel, EasyRepository> {

    @Override
    public void populate(final EasyRepositoryModel repository, final EasyRepository domain) throws ConversionException {
        if (repository instanceof EasySystemGitRepositoryModel model) {
            domain.setRelease(model.getRelease());
        }
    }

}
