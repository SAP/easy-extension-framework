/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.model;

import groovy.lang.GroovyObject;
import groovy.lang.MetaBeanProperty;

/**
 * Lets Groovy read the properties of a model that is written in Groovy, such as <code>model.pk</code>.
 * <p>
 * Every model of SAP Commerce has a method <code>getProperty(String)</code> for its attributes. In a class that is
 * written in Groovy, it also takes the place of Groovy's own method with this name, so <code>model.pk</code> would be the
 * attribute <code>pk</code> and not <code>getPk()</code>.
 */
public final class EasyModelProperties {

    private EasyModelProperties() {
    }

    /**
     * @return <code>true</code> if the class of the model has a method such as <code>getPk()</code> for the name
     */
    public static boolean hasGetter(final GroovyObject model, final String name) {
        return model.getMetaClass().hasProperty(model, name) instanceof MetaBeanProperty property && property.getGetter() != null;
    }

}
