/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.easytype.utils.impl;

import de.hybris.bootstrap.annotations.Accessor
import de.hybris.platform.core.model.ItemModel
import de.hybris.platform.servicelayer.model.ItemModelContext

class CustomTypeModel extends ItemModel{
    public static final String _TYPECODE = "CustomType"
    public static final String CODE = "code"
    public static final String NAME = "name"
    public static final String DESCRIPTION = "description"


    CustomTypeModel(){
        super()
    }

    CustomTypeModel(final ItemModelContext ctx)
    {
        super(ctx)
    }

    @Accessor(qualifier = CODE, type = Accessor.Type.GETTER)
    String getCode()
    {
        return getPersistenceContext().getPropertyValue(CODE)
    }

    @Accessor(qualifier = CODE, type = Accessor.Type.SETTER)
    void setCode(final String value)
    {
        getPersistenceContext().setPropertyValue(CODE, value)
    }


    @Accessor(qualifier = NAME, type = Accessor.Type.GETTER)
    String getName()
    {
        return getPersistenceContext().getPropertyValue(NAME)
    }

    @Accessor(qualifier = NAME, type = Accessor.Type.SETTER)
    void setName(final String value)
    {
        getPersistenceContext().setPropertyValue(NAME, value)
    }

    @Accessor(qualifier = DESCRIPTION, type = Accessor.Type.GETTER)
    String getDescription()
    {
        return getPersistenceContext().getPropertyValue(DESCRIPTION)
    }

    @Accessor(qualifier = DESCRIPTION, type = Accessor.Type.SETTER)
    void setDescription(final String value)
    {
        getPersistenceContext().setPropertyValue(DESCRIPTION, value)
    }
}