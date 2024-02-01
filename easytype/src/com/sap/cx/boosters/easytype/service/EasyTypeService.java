/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service;

import de.hybris.platform.core.model.type.TypeModel;

/**
 * The interface Easy type service.
 */
public interface EasyTypeService<T, M extends TypeModel> {

    M createOrUpdate(T type);

}
