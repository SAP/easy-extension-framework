package com.sap.cx.boosters.easyrest.occ.interceptors;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
import com.sap.cx.boosters.easyrest.enums.ResponseContentType;
import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import com.sap.cx.boosters.easyrest.util.http.EasyRestResponseHandler;

import groovy.json.JsonSlurper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class EasyRestInterceptor implements HandlerInterceptor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestInterceptor.class);

    private static final String ROLE_PREFIX = "ROLE_%s";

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

            if (!checkAuthorization(response, easyrest)) {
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
            restResponse = easyRestService.executeBySpring(springBean, ctx);

            if (restResponse.getStream() != null) {
                writeStream(response, easyrest, restResponse);
            } else {
                writeBody(response, easyrest, restResponse);
            }

            return false; // stop further handling
        }
        return true;
    }

    private void writeBody(HttpServletResponse response, EasyRestModel easyrest, EasyRestResponse restResponse) throws IOException {
        response.setContentType("application/json");
        ResponseEntity<?> responseEntity = (ResponseEntity<?>) easyRestResponseHandler.getResponse(easyrest, restResponse);
        response.setStatus(responseEntity.getStatusCode().value());
        responseEntity.getHeaders().asSingleValueMap().forEach(response::setHeader);
        final Object body = responseEntity.getBody();
        if (body instanceof CharSequence && easyrest.getContentType() != null && easyrest.getContentType() != ResponseContentType.JSON) {
            // The service gives the text as the caller should get it. As JSON, it would be in quotes
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(body.toString());
        } else {
            response.getWriter().write(new ObjectMapper().writeValueAsString(body));
        }
    }

    private void writeStream(HttpServletResponse response, EasyRestModel easyrest, EasyRestResponse restResponse) throws IOException {
        try (InputStream ignored = restResponse.getStream()) {
            // Also sets the status and the headers
            ((StreamingResponseBody) easyRestResponseHandler.getResponse(easyrest, restResponse)).writeTo(response.getOutputStream());
        }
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
        ctx.setSpringBean(easyrest.getSpringBean());
        ctx.setEasyRest(easyrest);
        ctx.setParts(parts);
        return ctx;
    }

    private boolean checkAuthorization(HttpServletResponse response, EasyRestModel easyrest) throws Exception {
        if (easyrest.getAuthenticationMethod() != AuthenticationMethod.NONE) {
            final Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            // OCC gives a caller without a token the user "anonymous", which counts as authenticated
            if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
                LOG.debug("[checkAuthorization] Not authenticated");
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Not authenticated.");
                return false;
            }
            if (!isAuthorized(auth, easyrest.getEasyRestGroup())) {
                LOG.debug("[checkAuthorization] No access.");
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "No access.");
                return false;
            }
        } else if (easyrest.getEasyRestGroup() != null
                && CollectionUtils.isNotEmpty(easyrest.getEasyRestGroup().getAllowedAuthorities())) {
            // Allowed authorities require an authentication method; refuse by default
            LOG.debug("[checkAuthorization] No access to '{}': allowed authorities defined but no authentication method set.", easyrest.getName());
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "No access.");
            return false;
        }
        return true;
    }

    private boolean isAuthorized(Authentication auth, EasyRestGroupModel group) {
        if (group == null || CollectionUtils.isEmpty(group.getAllowedAuthorities())) {
            return true;
        }
        final Set<String> allowed = group.getAllowedAuthorities().stream()
                .map(g -> String.format(ROLE_PREFIX, StringUtils.upperCase(g.getUid())))
                .collect(Collectors.toSet());
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(allowed::contains);
    }
}
