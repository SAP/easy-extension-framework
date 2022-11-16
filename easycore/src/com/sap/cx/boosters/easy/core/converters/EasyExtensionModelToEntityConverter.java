/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.converters;

import org.springframework.core.convert.converter.Converter;
import org.springframework.core.convert.support.ConfigurableConversionService;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;


public class EasyExtensionModelToEntityConverter implements Converter<EasyExtensionModel, EasyExtension>
{
	private final ConfigurableConversionService conversionService;

	public EasyExtensionModelToEntityConverter(final ConfigurableConversionService conversionService)
	{
		super();
		this.conversionService = conversionService;
		this.conversionService.addConverter(this);
	}



	@Override
	public EasyExtension convert(final EasyExtensionModel source)
	{
		return EasyExtension.builder().withId(source.getId()).withVersion(source.getVersion()).withName(source.getName())
				.withIcon(source.getIcon())
				.withGroovyMainPath(source.getGroovyMainPath())
				.withGroovyTestPath(source.getGroovyTestPath()).withInit(source.getInit()).withPath(source.getPath())
				.build();
	}

}
