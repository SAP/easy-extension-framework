package com.sap.cx.boosters.easyrest.occ.interceptors;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import com.sap.cx.boosters.easyrest.util.http.EasyRestResponseHandler;

import groovy.json.JsonSlurper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class EasyRestInterceptor implements HandlerInterceptor {

    private EasyRestService easyRestService;
    private EasyRestRequestHandler easyRestRequestHandler;
    private EasyRestResponseHandler easyRestResponseHandler;

    public void setEasyRestService(EasyRestService easyRestService) {
        this.easyRestService = easyRestService;
    }

    public void setEasyRestRequestHandler(EasyRestRequestHandler easyRestRequestHandler) {
        this.easyRestRequestHandler = easyRestRequestHandler;
    }

    public void setEasyRestResponseHandler(EasyRestResponseHandler easyRestResponseHandler) {
        this.easyRestResponseHandler = easyRestResponseHandler;
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull Object handler) throws Exception {
        if (request.getRequestURI().contains("/easy/")) {

            final EasyRestModel easyrest = easyRestRequestHandler.getEasyRest();
            if (easyrest == null) {
                // The validator filter should already have blocked this; defensive check
                response.setStatus(jakarta.servlet.http.HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write("Service not found");
                return false;
            }

            final EasyRestContext ctx = buildContext(
                easyRestRequestHandler.getPath(),
                easyRestRequestHandler.getParameters(),
                easyRestRequestHandler.getPathParameters(),
                easyRestRequestHandler.getBody(),
                easyRestRequestHandler.getHeaders(),
                easyRestRequestHandler.getParts(),
                easyrest
            );

            EasyRestResponse restResponse;
            String springBean = easyrest.getSpringBean();
            if (StringUtils.isNotEmpty(springBean)) {
                restResponse = easyRestService.executeBySpring(springBean, ctx);
            } else {
                restResponse = easyRestService.executeByScript(easyrest.getScript(), ctx);
            }

            response.setContentType("application/json");
            ResponseEntity<?> responseEntity =
                (ResponseEntity<?>) easyRestResponseHandler.getResponse(easyrest, restResponse);
            response.setStatus(responseEntity.getStatusCode().value());
            responseEntity.getHeaders().asSingleValueMap().forEach(response::setHeader);
            response.getWriter().write(
                new ObjectMapper().writeValueAsString(
                    responseEntity.getBody()
                )
            );

            return false; // stop further handling
        }
        return true;
    }

    private EasyRestContext buildContext(String path, Map<String, String[]> parameters,
        Map<String, String> pathParameters, String body, Map<String, String> requestHeaders, Collection<Part> parts,
        EasyRestModel easyrest) {
        var ctx = new EasyRestContext();

        ctx.setPath(path);

        Map<String, String> myParameters = new HashMap<>();
        if (parameters != null) {
            for (Map.Entry<String, String[]> parameter : parameters.entrySet()) {
                String[] values = parameter.getValue();
                if (values != null && values.length > 0) {
                    myParameters.put(parameter.getKey(), values[0]);
                }
            }
        }
        ctx.setParameters(myParameters);

        ctx.setParametersValues(parameters);
        ctx.setPathParameters(pathParameters);

        if (body != null) {
            if (easyrest.getFormat() == RequestDataFormat.JSON) {
                var jsonSlurper = new JsonSlurper();
                ctx.setBody(jsonSlurper.parseText(body));
            } else {
                // For XML, FORM, MULTIPART or unspecified formats, pass body as-is
                ctx.setBody(body);
            }
        }

        ctx.setRequestHeaders(requestHeaders);
        ctx.setSecret(easyrest.getSecret());
        ctx.setSpringBean(easyrest.getSpringBean());
        ctx.setScript(easyrest.getScript());
        ctx.setEasyRest(easyrest);
        ctx.setParts(parts);
        return ctx;
    }
}
