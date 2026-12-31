/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import groovy.lang.Closure;
import groovy.lang.Script;
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader;

/**
 * The base class of the scripts in <code>src/main/backoffice</code>, which makes <code>easyBackofficeBeans { … }</code> known.
 */
public abstract class EasyBackofficeBeansScript extends Script {

    private GroovyBeanDefinitionReader reader;

    /**
     * Defines beans for the context of the Backoffice in the same way as <code>beans { … }</code> of Spring.
     *
     * @param definitions the definitions
     */
    public void easyBackofficeBeans(final Closure<?> definitions) {
        reader.beans(definitions);
    }

    void setReader(final GroovyBeanDefinitionReader reader) {
        this.reader = reader;
    }

}
