package com.sap.cx.boosters.easy.core.repository.populator;

import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;

public class EasyGitRepositoryModelToDomainPopulator implements Populator<EasyRepositoryModel, EasyRepository> {

    @Override
    public void populate(EasyRepositoryModel repository, EasyRepository domain) throws ConversionException {
        if (repository instanceof EasyGitRepositoryModel) {
            EasyGitRepositoryModel model = (EasyGitRepositoryModel) repository;
            domain.setUrl(model.getUrl());
            domain.setLogin(model.getLogin());
            domain.setBranch(model.getBranch());
        }
    }

}
