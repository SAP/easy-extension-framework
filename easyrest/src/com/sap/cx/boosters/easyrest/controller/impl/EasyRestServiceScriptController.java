/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.controller.impl;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;

import com.sap.cx.boosters.easyrest.controller.EasyRestServiceController;

import de.hybris.platform.scripting.engine.ScriptExecutable;
import de.hybris.platform.scripting.engine.ScriptExecutionResult;
import de.hybris.platform.scripting.engine.ScriptingLanguagesService;
import de.hybris.platform.scripting.engine.content.ScriptContent;
import de.hybris.platform.scripting.engine.content.impl.SimpleScriptContent;
import de.hybris.platform.scripting.enums.ScriptType;

public class EasyRestServiceScriptController implements EasyRestServiceController {
	
	@Autowired
	private ScriptingLanguagesService scriptingLanguagesService;
	
	@SuppressWarnings("unchecked")
	public 	Map<String, Object> execute(Map<String, Object> ctx) {
		String script = (String) ctx.get("script");
		ScriptContent scriptContent = new SimpleScriptContent(ScriptType.GROOVY.getCode(), script);
		ScriptExecutable executable = scriptingLanguagesService.getExecutableByContent(scriptContent);
		
		Map<String, Object> response = new HashMap<>();
		ctx.put("response", response);
		ScriptExecutionResult result = executable.execute(ctx);

		if (result == null || result.getScriptResult() == null) {
			return response;
		}
		return (Map<String, Object>) result.getScriptResult();
	}

}
