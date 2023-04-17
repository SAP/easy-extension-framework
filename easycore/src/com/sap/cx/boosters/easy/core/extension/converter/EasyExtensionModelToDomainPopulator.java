/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.converter;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.apache.commons.lang3.BooleanUtils;


/**
 * This implementation class populates the attributed of {@link EasyExtension} domain from {@link EasyExtensionModel}
 */
public class EasyExtensionModelToDomainPopulator implements Populator<EasyExtensionModel, EasyExtension> {

    @Override
    public void populate(final EasyExtensionModel source, final EasyExtension prototype) throws ConversionException {
        ServicesUtil.validateParameterNotNullStandardMessage("source", source);
        prototype.withId(source.getId()).withAvailableVersion(source.getAvailableVersion())
                .withInstalledVersion(source.getInstalledVersion()).withName(source.getName())
                .withIcon(source.getIcon()).withDescription(source.getDescription())
                .withInstalled(BooleanUtils.isTrue(source.getInstalled()))
                .withGroovyMainPath(source.getGroovyMainPath()).withGroovyTestPath(source.getGroovyTestPath())
                .withInit(source.getInit()).withPath(source.getPath()).withRepoCode(source.getRepository().getCode())
                .withOrphaned(BooleanUtils.isTrue(source.getOrphaned()));
    }

}
