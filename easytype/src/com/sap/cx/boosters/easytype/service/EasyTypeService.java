/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easytype.persistence.data.AbstractEasyType;
import de.hybris.platform.core.model.type.TypeModel;

/**
 * The interface Easy type service.
 */
public interface EasyTypeService<T extends AbstractEasyType, M extends TypeModel> {

    M createOrUpdate(T type) throws EasyCoreException;

}
