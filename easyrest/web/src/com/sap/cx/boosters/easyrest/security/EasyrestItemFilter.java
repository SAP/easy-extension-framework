package com.sap.cx.boosters.easyrest.security;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.impl.DefaultEasyRestService;
import de.hybris.platform.servicelayer.session.SessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Required;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

public class EasyrestItemFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(EasyrestItemFilter.class);
    private SessionService sessionService;
    private EasyRestService easyRestService;

    @Override
    protected void doFilterInternal(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse, FilterChain filterChain) throws ServletException, IOException {

        String path = httpServletRequest.getServletPath();
        if("/swagger-ui".equals(path)) {
            ServletUriComponentsBuilder builder = ServletUriComponentsBuilder.fromRequest(httpServletRequest);
            final String uri = String.format("%s/", builder.build().getPath());
            builder.replacePath(uri);
            httpServletResponse.setStatus(HttpStatus.MOVED_PERMANENTLY.value());
            httpServletResponse.setHeader(HttpHeaders.LOCATION, builder.toUriString());
            httpServletResponse.sendRedirect(uri);
        } else {
            //retrieve the EasyRest item as query its configured AuthenticationMethod
            EasyRestModel easyRestModel = findEasyRestByPath(httpServletRequest);
            if(easyRestModel != null) {
                sessionService.setAttribute("easyrestItem", easyRestModel);
            }
            filterChain.doFilter(httpServletRequest, httpServletResponse);
        }

    }

    private EasyRestModel findEasyRestByPath(HttpServletRequest httpServletRequest) {
        EasyRestModel easyRestModel = null;

        String method = httpServletRequest.getMethod().toUpperCase().trim();
        String path = httpServletRequest.getServletPath();
        if (path.startsWith("/"))
            path = path.substring(1);

        //check Easy REST Service path
        Map<DefaultEasyRestService.EasyRestPathMethod, Map<String, String>> easyRestMatchingMethods = easyRestService.getEasyRestsByPath(path);

        if (easyRestMatchingMethods.size() == 0)
        {
            LOG.debug("[process] Service not found " + path);
            return easyRestModel;
        }

        //Check easyrest method
        for (Map.Entry<DefaultEasyRestService.EasyRestPathMethod, Map<String, String>> easyRestMatchingMethod : easyRestMatchingMethods.entrySet()) {
            String localMethod = easyRestMatchingMethod.getKey().getMethod().toString();
            LOG.debug("[process] easyrest method:{}", localMethod);

            if (localMethod.equals(method))
            {
                easyRestModel = easyRestMatchingMethod.getKey().getEasyRestModel();
                break;
            }
        }

        if (easyRestModel == null)
        {
            LOG.debug("[process] Invalid method");
        }
        return easyRestModel;
    }

    @Required
    public void setSessionService(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @Required
    public void setEasyRestService(EasyRestService easyRestService) {
        this.easyRestService = easyRestService;
    }

}
