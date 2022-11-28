/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.converters;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.Repository;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import de.hybris.platform.converters.Converters;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.dto.converter.Converter;

import java.util.List;


/**
 * converts item model to DTO entity
 */
public class RepositoryModelToEntityConverter implements Converter<RepositoryModel, Repository> {
    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    @Override
    public Repository convert(final RepositoryModel repository) {
        return convert(repository, Repository.instance());
    }

    @Override
    public Repository convert(RepositoryModel repository, Repository prototype) throws ConversionException {
        final List<EasyExtension> extensionEntities = Converters.convertAll(repository.getExtensions(),
                extensionModelToEntityConverter);

        return prototype.withBranch(repository.getBranch()).withCode(repository.getCode()).withLocation(repository.getLocation())
                .withLogin(repository.getLogin()).withName(repository.getName()).withUrl(repository.getURL()).withValidated(repository.getValidated())
                .withExtensions(extensionEntities);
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
