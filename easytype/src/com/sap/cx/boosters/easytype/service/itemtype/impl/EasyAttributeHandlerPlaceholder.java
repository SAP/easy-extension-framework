/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl;

import de.hybris.platform.servicelayer.exceptions.SystemException;
import de.hybris.platform.servicelayer.model.AbstractItemModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import de.hybris.platform.servicelayer.model.attribute.DynamicLocalizedAttributeHandler;
import org.springframework.beans.factory.BeanFactory;

import java.util.Locale;

/**
 * Stands in for the handler of a dynamic attribute while its easy extension is not loaded.
 * <p>
 * SAP Commerce keeps the handlers of a type. So it can still hold this one when the extension is loaded, and each call looks
 * for the bean again.
 */
class EasyAttributeHandlerPlaceholder implements DynamicLocalizedAttributeHandler<Object, AbstractItemModel> {

    private final BeanFactory beanFactory;

    private final String beanName;

    EasyAttributeHandlerPlaceholder(final BeanFactory beanFactory, final String beanName) {
        this.beanFactory = beanFactory;
        this.beanName = beanName;
    }

    @Override
    public Object get(final AbstractItemModel model) {
        return getHandler().get(model);
    }

    @Override
    public void set(final AbstractItemModel model, final Object value) {
        getHandler().set(model, value);
    }

    /** As SAP Commerce does it: a handler that knows no languages is asked without one. */
    @Override
    public Object get(final AbstractItemModel model, final Locale locale) {
        final DynamicAttributeHandler<Object, AbstractItemModel> handler = getHandler();
        return handler instanceof DynamicLocalizedAttributeHandler<Object, AbstractItemModel> localized ? localized.get(model, locale) : handler.get(model);
    }

    @Override
    public void set(final AbstractItemModel model, final Object value, final Locale locale) {
        final DynamicAttributeHandler<Object, AbstractItemModel> handler = getHandler();
        if (handler instanceof DynamicLocalizedAttributeHandler<Object, AbstractItemModel> localized) {
            localized.set(model, value, locale);
        } else {
            handler.set(model, value);
        }
    }

    @SuppressWarnings("unchecked")
    private DynamicAttributeHandler<Object, AbstractItemModel> getHandler() {
        final Object handler = beanFactory.containsBean(beanName) ? beanFactory.getBean(beanName) : this;
        if (handler instanceof EasyAttributeHandlerPlaceholder) {
            throw new SystemException("The dynamic attribute can't be read or written, because the easy extension with its handler '%s' is not loaded.".formatted(beanName));
        }
        return (DynamicAttributeHandler<Object, AbstractItemModel>) handler;
    }
}
