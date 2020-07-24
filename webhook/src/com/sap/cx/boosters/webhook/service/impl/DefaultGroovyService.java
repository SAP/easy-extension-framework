/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.sap.cx.boosters.webhook.service.GroovyService;

import groovy.lang.Binding;
import groovy.lang.GroovyClassLoader;
import groovy.lang.GroovyShell;


@Component("GroovyService")
public class DefaultGroovyService implements GroovyService {

	private static final String WEBHOOK_GROOVY = "Webhook.groovy";

	private static final Logger LOG = LoggerFactory.getLogger(DefaultGroovyService.class);

	private final GroovyShell shell;
	private final GroovyClassLoader loader;


	public DefaultGroovyService() {

		loader = new GroovyClassLoader();
		shell = new GroovyShell(loader, new Binding());
	}


	@Override
	public Object executeGroovy(final String script, final String[] groovyArgs) {

		LOG.debug("Entering DefaultGroovyService.executeGroovy()");
		try {
			LOG.debug("Groovy Script:[{}]", script);
			LOG.debug("Executing Groovy script with parameters:{}", groovyArgs);

			final Object returnValue = shell.run(script, WEBHOOK_GROOVY, groovyArgs);

			return returnValue;
		}
		finally {
			LOG.debug("Exiting DefaultGroovyService.executeGroovy()");
		}
	}

}
