/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.converters;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.apache.commons.lang3.BooleanUtils;


/**
 * The type Easy extension model to entity converter.
 */
public class EasyExtensionModelToEntityConverter implements Converter<EasyExtensionModel, EasyExtension> {
    @Override
    public EasyExtension convert(final EasyExtensionModel source) {
        return convert(source, EasyExtension.instance());
    }

    @Override
    public EasyExtension convert(final EasyExtensionModel source, final EasyExtension prototype) throws ConversionException {
        ServicesUtil.validateParameterNotNullStandardMessage("source", source);
        return prototype.withId(source.getId()).withAvailableVersion(source.getAvailableVersion())
                .withInstalledVersion(source.getInstalledVersion()).withName(source.getName())
                .withIcon(source.getIcon()).withDescription(source.getDescription())
                .withInstalled(BooleanUtils.isTrue(source.getInstalled()))
                .withGroovyMainPath(source.getGroovyMainPath()).withGroovyTestPath(source.getGroovyTestPath())
                .withInit(source.getInit()).withPath(source.getPath()).withRepoCode(source.getRepository().getCode());
    }

}
