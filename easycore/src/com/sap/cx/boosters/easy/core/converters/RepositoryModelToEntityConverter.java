/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.converters;

import org.springframework.core.convert.converter.Converter;

import com.sap.cx.boosters.easy.core.domain.Repository;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;


/**
 * @author i303764 Pawel Wolanski
 *
 *         converts item model to DTO entity
 */
public class RepositoryModelToEntityConverter implements Converter<RepositoryModel, Repository>
{

	@Override
	public Repository convert(final RepositoryModel from)
	{
		return Repository.builder().withBranch(from.getBranch()).withCode(from.getCode()).withLocation(from.getLocation())
				.withLogin(from.getLogin()).withName(from.getName()).withURL(from.getURL()).withValidated(from.getValidated())
				.build();
	}

}
