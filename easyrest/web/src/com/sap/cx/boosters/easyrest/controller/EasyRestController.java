/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.controller;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.EasyrestCSRFTokenValidator;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.util.http.RequestHandler;
import com.sap.cx.boosters.easyrest.util.http.ResponseHandler;
import de.hybris.platform.servicelayer.session.SessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;


@Controller
public class EasyRestController {
	
	@Autowired
	private EasyRestService easyRestService;

	@Autowired
	private SessionService sessionService;

	@Autowired
	private RequestHandler requestHandler;

	@Autowired
	private ResponseHandler responseHandler;

	@Autowired
	private EasyrestCSRFTokenValidator csrfTokenValidator;

	private static final Logger LOG = LoggerFactory.getLogger(EasyRestController.class);

	@CrossOrigin
	@RequestMapping(value = "/**")
	@ResponseBody
	public Object process() {
		EasyRestModel easyrest = sessionService.getAttribute("easyrestItem");
		final EasyRestContext ctx = sessionService.getAttribute("easyrestContext");
		//check oauth
		//TODO - This last authentication check should happen in a filter instead of controller
		AuthenticationMethod authenticationMethod = easyrest.getAuthenticationMethod();
		if (!authenticationMethod.equals(authenticationMethod.NONE))
		{
			Authentication auth = SecurityContextHolder.getContext().getAuthentication();
			if (auth==null || !auth.isAuthenticated())
			{
				LOG.debug("[process] Not authenticated");
				return new ResponseEntity<String>("Not authenticated", HttpStatus.UNAUTHORIZED);
			}
						
			//We should put the ROLE as an attribute of EASYREST item and check the roles 
			/*if (!(request.isUserInRole("ROLE_EASYREST")
					|| request.isUserInRole("ROLE_ADMINGROUP")
					|| request.isUserInRole("ROLE_CUSTOMERGROUP")
					))
			{
				LOG.debug("[process] Authorities: {}", auth.getAuthorities());
				LOG.debug("[process] User roles not authorized");
				return new ResponseEntity<String>("User missing ROLE_EASYREST role", HttpStatus.UNAUTHORIZED);
			}*/
		}

		//execute Groovy
		EasyRestResponse response;
        String springBean = easyrest.getSpringBean();
		if (springBean != null && !springBean.equals(""))
		{
			response = easyRestService.executeBySpring(easyrest.getSpringBean(), ctx);
		}
		else
		{
			response = easyRestService.executeByScript(easyrest.getScript(), ctx);
		}
		return responseHandler.getResponse(easyrest, response);
	}
}
