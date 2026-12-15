package com.sap.cx.boosters.easy.demo.easytype.model

import de.hybris.bootstrap.annotations.Accessor
import de.hybris.platform.core.model.ItemModel
import de.hybris.platform.servicelayer.model.ItemModelContext

class DemoModel extends ItemModel{

    public static final String _TYPECODE = 'Demo'

    public static final String CODE = 'code'

    public static final String MESSAGE = 'message'

    DemoModel(){
        super()
    }

    DemoModel(ItemModelContext context){
        super(context)
    }

    @Accessor(qualifier = CODE, type = Accessor.Type.GETTER)
    String getCode()
    {
        return getPersistenceContext().getPropertyValue(CODE)
    }

    @Accessor(qualifier = MESSAGE, type = Accessor.Type.GETTER)
    String getMessage()
    {
        return getPersistenceContext().getPropertyValue(MESSAGE)
    }

    @Accessor(qualifier = CODE, type = Accessor.Type.SETTER)
    void setCode(final String value)
    {
        getPersistenceContext().setPropertyValue(CODE, value)
    }

    @Accessor(qualifier = MESSAGE, type = Accessor.Type.SETTER)
    void setMessage(final String value)
    {
        getPersistenceContext().setPropertyValue(MESSAGE, value)
    }

}
