/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.converters;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.core.convert.converter.Converter;
import org.springframework.core.convert.support.ConfigurableConversionService;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.domain.Repository;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;


/**
 * @author i303764 Pawel Wolanski
 *
 *         converts item model to DTO entity
 */
public class RepositoryModelToEntityConverter implements Converter<RepositoryModel, Repository>
{
	private final ConfigurableConversionService conversionService;

	public RepositoryModelToEntityConverter(final ConfigurableConversionService conversionService)
	{
		super();
		this.conversionService = conversionService;
		this.conversionService.addConverter(this);
	}

	@Override
	public Repository convert(final RepositoryModel from)
	{
		final List<EasyExtension> extensionEntities = from.getExtensions().stream()
				.map(e -> conversionService.convert(e, EasyExtension.class))
				.sorted(Comparator.comparing(EasyExtension::getName))
					.collect(Collectors.toList());

		return Repository.builder().withBranch(from.getBranch()).withCode(from.getCode()).withLocation(from.getLocation())
				.withLogin(from.getLogin()).withName(from.getName()).withURL(from.getURL()).withValidated(from.getValidated())
				.withExtensions(extensionEntities)
				.build();
	}
}
