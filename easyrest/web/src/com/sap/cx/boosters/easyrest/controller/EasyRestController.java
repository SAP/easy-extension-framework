/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.controller;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import com.sap.cx.boosters.easyrest.util.http.EasyRestResponseHandler;
import groovy.json.JsonSlurper;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.Part;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.stream.Collectors;


@Controller
public class EasyRestController {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestController.class);
    private static final String ROLE_PREFIX = "ROLE_%s";

    @Resource
    private EasyRestService easyRestService;

    @Resource
    private EasyRestRequestHandler easyRestRequestHandler;

    @Resource
    private EasyRestResponseHandler easyRestResponseHandler;

    @CrossOrigin
    @RequestMapping(value = "/**")
    @ResponseBody
    public Object process() {

        final EasyRestModel easyrest = easyRestRequestHandler.getEasyRest();

        //TODO - This last authentication check should happen in a dedicated filter
        if (easyrest.getAuthenticationMethod() != AuthenticationMethod.NONE) {
            Authentication auth = SecurityContextHolder.getContext()
                    .getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                LOG.debug("[process] Not authenticated");
                return new ResponseEntity<>("Not authenticated.", HttpStatus.UNAUTHORIZED);
            }
            if(!isAuthorized(auth, easyrest.getEasyRestGroup())){
                LOG.debug("[process] No access.");
                return new ResponseEntity<>("No access.", HttpStatus.FORBIDDEN);
            }
        }

        //execute Groovy
        final EasyRestContext ctx = buildContext(easyRestRequestHandler.getPath(), easyRestRequestHandler.getParameters(), easyRestRequestHandler.getPathParameters(), easyRestRequestHandler.getBody(), easyRestRequestHandler.getHeaders(), easyRestRequestHandler.getParts(), easyrest);
        EasyRestResponse response;
        String springBean = easyrest.getSpringBean();
        if (StringUtils.isNotEmpty(springBean)) {
            response = easyRestService.executeBySpring(easyrest.getSpringBean(), ctx);
        } else {
            response = easyRestService.executeByScript(easyrest.getScript(), ctx);
        }
        return easyRestResponseHandler.getResponse(easyrest, response);
    }

    private boolean isAuthorized(final Authentication auth, final EasyRestGroupModel easyRestGroup) {
        if(null==easyRestGroup || CollectionUtils.isEmpty(easyRestGroup.getAllowedAuthorities())){
            return true;
        }else{
            Set<String> allowedAuthorities = easyRestGroup.getAllowedAuthorities().stream().map(group -> String.format(ROLE_PREFIX, StringUtils.upperCase(group.getUid()))).collect(Collectors.toSet());
            return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch(allowedAuthorities::contains);
        }
    }

    private EasyRestContext buildContext(String path, Map<String, String[]> parameters, Map<String, String> pathParameters, String body, Map<String, String> requestHeaders, Collection<Part> parts, EasyRestModel easyrest) {
        EasyRestContext ctx = new EasyRestContext();

        ctx.setPath(path);

        Map<String, String> myParameters = new HashMap<>();
        for (Entry<String, String[]> parameter : parameters.entrySet()) {
            myParameters.put(parameter.getKey(), parameter.getValue()[0]);
        }
        ctx.setParameters(myParameters);

        ctx.setParametersValues(parameters);
        ctx.setPathParameters(pathParameters);

        if (body != null && easyrest.getFormat() == RequestDataFormat.JSON) {
            JsonSlurper jsonSlurper = new JsonSlurper();
            ctx.setBody(jsonSlurper.parseText(body));
        }

        ctx.setRequestHeaders(requestHeaders);
        ctx.setSecret(easyrest.getSecret());
        ctx.setSpringBean(easyrest.getSpringBean());
        ctx.setScript(easyrest.getScript());
        ctx.setEasyRest(easyrest);
        ctx.setParts(parts);
        LOG.debug("Context built: {}", ctx);
        return ctx;
    }
}
