package com.sap.cx.boosters.easyrest.security;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.log.LogMessage;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.codec.Utf8;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.security.web.util.UrlUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.security.MessageDigest;

@Component
@RequestScope
public class EasyrestCSRFTokenValidator {
    private CsrfTokenRepository tokenRepository;

    private static final Logger LOG = LoggerFactory.getLogger(EasyrestCSRFTokenValidator.class);

    public Boolean validate(final HttpServletRequest request, final HttpServletResponse response) {
        Boolean valid = Boolean.FALSE;
        CsrfToken csrfToken = this.tokenRepository.loadToken(request);
        boolean missingToken = csrfToken == null;
        if (missingToken) {
            csrfToken = this.tokenRepository.generateToken(request);
            LOG.debug("CSRF token not found! Creating a new token: {}", csrfToken.getToken());
            this.tokenRepository.saveToken(csrfToken, request, response);
        }
        LOG.debug("Current CSRF token: {} | {} | {}", csrfToken.getToken(), csrfToken.getHeaderName(), csrfToken.getParameterName());
        LOG.debug("Adding new CSRF Token to request attribute: {}: {}", CsrfToken.class.getName(), csrfToken.getToken());
        request.setAttribute(CsrfToken.class.getName(), csrfToken);

        LOG.debug("Adding new CSRF Token to request attribute: {}: {}", csrfToken.getParameterName(), csrfToken.getToken());
        request.setAttribute(csrfToken.getParameterName(), csrfToken);
        String actualToken = request.getHeader(csrfToken.getHeaderName());
        LOG.debug("Current token: {}", csrfToken.getToken());
        LOG.debug("Actual token: {}", actualToken);
        if (actualToken == null) {
            actualToken = request.getParameter(csrfToken.getParameterName());
        }

        valid = equalsConstantTime(csrfToken.getToken(), actualToken);
        return valid;
    }

    private boolean equalsConstantTime(final String token, final String actual) {
        if (token == actual) {
            return true;
        } else if (token != null && actual != null) {
            byte[] expectedBytes = Utf8.encode(token);
            byte[] actualBytes = Utf8.encode(actual);
            return MessageDigest.isEqual(expectedBytes, actualBytes);
        } else {
            return false;
        }
    }

    public CsrfTokenRepository getTokenRepository() {
        return tokenRepository;
    }

    public void setTokenRepository(CsrfTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

}
