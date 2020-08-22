/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import com.sap.cx.boosters.webhook.dao.WebhookDao;
import com.sap.cx.boosters.webhook.model.WebhookModel;
import com.sap.cx.boosters.webhook.service.WebhookService;

import de.hybris.platform.scripting.engine.ScriptExecutable;
import de.hybris.platform.scripting.engine.ScriptExecutionResult;
import de.hybris.platform.scripting.engine.ScriptingLanguagesService;
import de.hybris.platform.scripting.engine.content.ScriptContent;
import de.hybris.platform.scripting.engine.content.impl.SimpleScriptContent;
import de.hybris.platform.scripting.enums.ScriptType;

public class DefaultWebhookService implements WebhookService {

	private static final Logger LOG = LoggerFactory.getLogger(DefaultWebhookService.class);

	@Autowired
	private WebhookDao webhookDaoImpl;
	
	@Autowired
	private ScriptingLanguagesService scriptingLanguagesService;

	@Override
	public List<WebhookModel> getWebhooksByPath(final String path) {

		return webhookDaoImpl.getWebhooksByPath(path);
	}
	
	@Override
	public WebhookModel getWebhookByPathAndMethod(final String path, final String method) {

		return webhookDaoImpl.getWebhookByPathAndMethod(path, method);
	}
	
	@Override
	public Map<String, Object> execute(final String script, final Map<String, Object> ctx) {        		
		LOG.debug("Groovy Script:[{}]", script);
		LOG.debug("Executing Groovy script with parameters:{}", ctx);
		
		Map<String, Object> response = new HashMap<String, Object>();
		ctx.put("response", response);
		
		try {		
			ScriptContent scriptContent = new SimpleScriptContent(ScriptType.GROOVY.getCode(), script);
			ScriptExecutable executable = scriptingLanguagesService.getExecutableByContent(scriptContent);
			ScriptExecutionResult result = executable.execute(ctx);

			if (result.getScriptResult() != null)
			{
				response = (Map<String, Object>) result.getScriptResult();
				if (response.get("responseCode") == null)
					response.put("responseCode", 200);
				else
				{
					try {
						int responseCode = ((Integer) response.get("responseCode"));
						response.put("responseCode", responseCode);
					} catch (ClassCastException e) {
						response.put("responseCode", 500);
						response.put("body", "Invalid response code");
					}
				}
								
				if (response.get("body") == null)
					response.put("body", "");
			}
			else
			{
				response.put("responseCode", 200);
				response.put("body", "");
			}

		} catch (Exception e) {
			LOG.error("Script execution error: " + e.getMessage());
			response.put("responseCode", 500);
			response.put("body", e.getMessage());
		}
		return response;
	}	

}