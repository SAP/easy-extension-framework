/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.populator;

import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.git.GitAddress;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;

/**
 * This populator populates the {@link EasyGitRepositoryModel} attributes from {@link EasyRepositoryModel}
 */
public class EasyGitRepositoryModelToDomainPopulator implements Populator<EasyRepositoryModel, EasyRepository> {

    @Override
    public void populate(final EasyRepositoryModel repository, final EasyRepository domain) throws ConversionException {
        if (repository instanceof EasyGitRepositoryModel model) {
            domain.setUrl(GitAddress.withoutLogin(model.getUrl()));
            domain.setLogin(model.getLogin());
            domain.setBranch(model.getBranch());
        }
    }

}
