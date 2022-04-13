package com.sap.cx.boosters.easyrest.security;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.impl.DefaultEasyRestService;
import com.sap.cx.boosters.easyrest.util.http.RequestHandler;
import de.hybris.platform.servicelayer.session.SessionService;
import groovy.json.JsonSlurper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Required;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import javax.ws.rs.core.MediaType;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;

public class EasyrestItemFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(EasyrestItemFilter.class);
    private SessionService sessionService;
    private EasyRestService easyRestService;
    private EasyrestCSRFTokenValidator csrfTokenValidator;
    private RequestHandler requestHandler;

    @Override
    protected void doFilterInternal(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse, FilterChain filterChain) throws ServletException, IOException {

        String path = httpServletRequest.getServletPath();
        if("/swagger-ui".equals(path)) {
            redirectToSwaggerUI(httpServletRequest, httpServletResponse);
        } else {
            //retrieve the EasyRest item as query its configured AuthenticationMethod
            String method = requestHandler.getMethod();
            String ctxPath = requestHandler.getPath();
            String contentType = requestHandler.getContentType();
            Map<String, String> parameters = requestHandler.getParameters();
            Map<String, String> requestHeaders = requestHandler.getHeaders();
            String body = getBody(httpServletRequest);
            Collection<Part> parts = null;

            if (contentType != null && contentType.startsWith("multipart/form-data")) {
                parts = requestHandler.getParts();
            }
            final Map<DefaultEasyRestService.EasyRestPathMethod, Map<String, String>> easyRestByPath = findEasyRestByPath(httpServletRequest);

            // Check if service exists
            if (easyRestByPath.size() == 0)
            {
                LOG.debug("[Item Filter] Service not found " + path);
                sendError(httpServletResponse, HttpStatus.NOT_FOUND.value(), "Service not found");
                return;
            }
            final EasyRestModel easyrest = findEasyRestByPathAndMethod(easyRestByPath, method, parameters);

            // Check if service can be invoked with the current HTTP method
            if (easyrest == null)
            {
                LOG.debug("[Item Filter] Invalid method");
                sendError(httpServletResponse, HttpStatus.NOT_FOUND.value(), "Invalid method");
                return;
            }

            // Check if CSRF is enabled for this service and if CSRF token is valid
            if (easyrest.isCSRF() && !isCSRFTokenValidForRequest(httpServletRequest, httpServletResponse)) {
                LOG.debug("[Item Filter] Checking CSRF token for this request at {}", easyrest.getName());
                sendError(httpServletResponse, HttpStatus.FORBIDDEN.value(), "Invalid CSRF token");
                return;
            }

            //check secure
            if (easyrest.isSSL() && !httpServletRequest.isSecure())
            {
                LOG.debug("[Item Filter] Should be secured");
                sendError(httpServletResponse, HttpStatus.BAD_REQUEST.value(), "Should be secured");
                return;
            }

            // Check if request format matches the content
            String formatError = checkRequestFormat(easyrest, contentType, method, body);
            if (formatError != null) {
                sendError(httpServletResponse, HttpStatus.BAD_REQUEST.value(), formatError);
                return;
            }

            LOG.debug("[Item Filter] path:{}\n content-type:{}\n method:{}\n parameterMap:{}\n headers:{}\n parts: {}\n body:{}\n", ctxPath, contentType, method, parameters, requestHeaders, parts, body);
            //execute Groovy
            final EasyRestContext ctx = buildContext(body, ctxPath, parameters, requestHeaders, parts, easyrest);

            sessionService.setAttribute("easyrestItem", easyrest);
            sessionService.setAttribute("easyrestContext", ctx);
            LOG.debug("Inspecting Servlet Response BEFORE.\n Status: {}\n Content-Type: {}\n Buffer Size: {}\n Header Names: {}\n", httpServletResponse.getStatus(), httpServletResponse.getContentType(), httpServletResponse.getBufferSize(), Arrays.toString(httpServletResponse.getHeaderNames().toArray()));
            filterChain.doFilter(httpServletRequest, httpServletResponse);
        }
    }

    private void redirectToSwaggerUI(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) throws IOException {
        ServletUriComponentsBuilder builder = ServletUriComponentsBuilder.fromRequest(httpServletRequest);
        final String uri = String.format("%s/", builder.build().getPath());
        builder.replacePath(uri);
        httpServletResponse.setStatus(HttpStatus.MOVED_PERMANENTLY.value());
        httpServletResponse.setHeader(HttpHeaders.LOCATION, builder.toUriString());
        httpServletResponse.sendRedirect(uri);
    }

    private Map<DefaultEasyRestService.EasyRestPathMethod, Map<String, String>> findEasyRestByPath(HttpServletRequest httpServletRequest) {
        String path = httpServletRequest.getServletPath();
        if (path.startsWith("/"))
            path = path.substring(1);

        //check Easy REST Service path
        return easyRestService.getEasyRestsByPath(path);
    }

    private EasyRestModel findEasyRestByPathAndMethod(Map<DefaultEasyRestService.EasyRestPathMethod, Map<String, String>> easyRests, String method, Map<String, String> parameters) {
        EasyRestModel easyRestModel = null;
        //Check easyrest method
        for (Map.Entry<DefaultEasyRestService.EasyRestPathMethod, Map<String, String>> easyRestMatchingMethod : easyRests.entrySet()) {
            String localMethod = easyRestMatchingMethod.getKey().getMethod().toString();
            LOG.debug("[Item Filter] easyrest method:{}", localMethod);

            if (localMethod.equals(method))
            {
                easyRestModel = easyRestMatchingMethod.getKey().getEasyRestModel();
                parameters.putAll(easyRestMatchingMethod.getValue());
                break;
            }
        }

        if (easyRestModel == null)
        {
            LOG.debug("[Item Filter] Invalid method");
        }
        return easyRestModel;
    }

    private boolean isCSRFTokenValidForRequest(HttpServletRequest request, HttpServletResponse response) {
        Boolean valid = csrfTokenValidator.validate(request, response);
        LOG.debug("[Item Filter] CSRF token validation returned with {}", valid);
        return valid;
    }

    private void sendError(HttpServletResponse httpServletResponse, int httpCode, String message) throws IOException {
        httpServletResponse.setStatus(httpCode);
        final PrintWriter writer = httpServletResponse.getWriter();
        writer.write(message);
        writer.flush();
    }

    private String getBody(HttpServletRequest request) throws IOException {
        EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(request);
        return wrapper.getBody();
    }

    private EasyRestContext buildContext(String body, String path, Map<String, String> parameters, Map<String, String> requestHeaders, Collection<Part> parts, EasyRestModel easyrest) {
        EasyRestContext ctx = new EasyRestContext();

        ctx.setPath(path);
        ctx.setParameters(parameters);

        if (body != null && easyrest.getFormat().equals(RequestDataFormat.JSON))
        {
            JsonSlurper jsonSlurper = new JsonSlurper();
            ctx.setBody(jsonSlurper.parseText(body));
        }

        ctx.setRequestHeaders(requestHeaders);
        ctx.setSecret(easyrest.getSecret());
        ctx.setSpringBean(easyrest.getSpringBean());
        ctx.setScript(easyrest.getScript());
        ctx.setEasyRest(easyrest);
        ctx.setParts(parts);
        LOG.debug("[Item Filter] Context built: {}", ctx);
        return ctx;
    }

    private String checkRequestFormat(EasyRestModel easyrest, String contentType, String method, String body)
    {
        if (contentType == null || contentType.isEmpty())
            return null;

        //Ignore if this is not “create” or “update” operations
        if (!(method.equals(HttpMethod.POST.toString()) || method.equals(HttpMethod.PUT.toString()) ||  method.equals(HttpMethod.PATCH.toString())))
        {

            return null;
        }

        //check format
        RequestDataFormat format = easyrest.getFormat();
        if (format.equals(RequestDataFormat.JSON))
        {
            if (!contentType.startsWith(MediaType.APPLICATION_JSON))
            {
                LOG.debug("[Item Filter] Invalid content type");
                return "Invalid content type";
            }

            //check JSON format
            if (!easyRestService.isValidJSON(body))
            {
                LOG.debug("[Item Filter] Invalid JSON format");
                return "Invalid JSON format";
            }

        }
        else if (format.equals(RequestDataFormat.XML))
        {
            if (!contentType.startsWith(MediaType.APPLICATION_XML))
            {
                LOG.debug("[Item Filter] Invalid content type");
                return "Invalid content type";
            }

            if (!easyRestService.isValidXML(body))
            {
                LOG.debug("[Item Filter] Invalid XML format");
                return "Invalid XML format";
            }
        }
        else if (format.equals(RequestDataFormat.FORM))
        {
            if (!contentType.startsWith(MediaType.APPLICATION_FORM_URLENCODED))
            {
                LOG.debug("[Item Filter] Invalid content type");
                return "Invalid content type";
            }
        }

        else if (format.equals(RequestDataFormat.MULTIPART))
        {
            if (!contentType.startsWith(MediaType.MULTIPART_FORM_DATA))
            {
                LOG.debug("[Item Filter] Invalid content type");
                return "Invalid content type";
            }
        }
        return null;
    }

    @Required
    public void setSessionService(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @Required
    public void setEasyRestService(EasyRestService easyRestService) {
        this.easyRestService = easyRestService;
    }

    public void setCsrfTokenValidator(EasyrestCSRFTokenValidator csrfTokenValidator) {
        this.csrfTokenValidator = csrfTokenValidator;
    }

    public void setRequestHandler(RequestHandler requestHandler) {
        this.requestHandler = requestHandler;
    }
}
