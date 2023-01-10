/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.converters;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyGitRepository;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.converters.Converters;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.dto.converter.Converter;

import java.util.List;


/**
 * converts item model to DTO entity
 */
public class RepositoryModelToEntityConverter implements Converter<EasyRepositoryModel, EasyRepository> {
    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    @Override
    public EasyRepository convert(final EasyRepositoryModel repository) {
        EasyRepository prototype;
        if(repository instanceof EasyGitRepositoryModel){
            prototype = EasyGitRepository.instance();
        }else{
            prototype = EasyRepository.instance();
        }
        return convert(repository, prototype);
    }

    @Override
    public EasyRepository convert(EasyRepositoryModel repository, EasyRepository prototype) throws ConversionException {
        final List<EasyExtension> extensionEntities = Converters.convertAll(repository.getExtensions(),
                extensionModelToEntityConverter);

        prototype.withCode(repository.getCode()).withLocation(repository.getLocation())
                .withName(repository.getName()).withValidated(repository.getValidated())
                .withExtensions(extensionEntities);

        if(repository instanceof EasyGitRepositoryModel gitRepository){
            EasyGitRepository gitRepositoryPrototype = (EasyGitRepository) prototype;
            gitRepositoryPrototype.withBranch(gitRepository.getBranch()).withLogin(gitRepository.getLogin()).withUrl(gitRepository.getUrl());
        }

        return prototype;
    }

    /**
     * Sets extension model to entity converter.
     *
     * @param extensionModelToEntityConverter the extension model to entity converter
     */
    public void setExtensionModelToEntityConverter(Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter) {
        this.extensionModelToEntityConverter = extensionModelToEntityConverter;
    }
}
