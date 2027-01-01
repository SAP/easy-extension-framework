/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.codec.Utf8;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;

import java.security.MessageDigest;

public class EasyRestCSRFTokenValidator {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestCSRFTokenValidator.class);

    private CsrfTokenRepository tokenRepository;

    public Boolean validate(final HttpServletRequest request, final HttpServletResponse response) {
        boolean valid;
        var csrfToken = this.tokenRepository.loadToken(request);
        if (null == csrfToken) {
            csrfToken = this.tokenRepository.generateToken(request);
            LOG.debug("CSRF token not found! Created a new token.");
            this.tokenRepository.saveToken(csrfToken, request, response);
        }
        LOG.debug("The CSRF token is expected in the header {} or the parameter {}", csrfToken.getHeaderName(), csrfToken.getParameterName());
        request.setAttribute(CsrfToken.class.getName(), csrfToken);

        request.setAttribute(csrfToken.getParameterName(), csrfToken);
        String actualToken = request.getHeader(csrfToken.getHeaderName());
        if (actualToken == null) {
            actualToken = request.getParameter(csrfToken.getParameterName());
        }

        valid = equalsConstantTime(csrfToken.getToken(), actualToken);
        return valid;
    }

    private boolean equalsConstantTime(final String token, final String actual) {
        if (Strings.CS.equals(token, actual)) {
            return true;
        } else if (token != null && actual != null) {
            return MessageDigest.isEqual(Utf8.encode(token), Utf8.encode(actual));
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
