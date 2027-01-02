/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi;

import com.sap.cx.boosters.easy.core.adminapi.data.ErrorListData;
import com.sap.cx.boosters.easy.core.adminapi.data.StartedEventData;
import com.sap.cx.boosters.easy.core.adminapi.data.StrictRequest;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.security.EasyConsoleRoles;
import com.sap.cx.boosters.easy.core.security.EasySecrets;
import de.hybris.platform.core.locking.ItemLockedForProcessingException;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.exceptions.ModelSavingException;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ValidationException;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * The rights and the errors of the Admin API of the framework.
 * <p>
 * SAP Commerce finds the controllers because "adminapi" is a part of their package. Its web application already refuses calls
 * without an access token of an administrator. The check here is made in addition, before each method of each controller.
 */
public abstract class AbstractEasyAdminApiController {

    /** The scope of access tokens that may only read */
    public static final String SCOPE_VIEWER = "easy_viewer";

    /** The scope of access tokens that may read and change */
    public static final String SCOPE_ADMIN = "easy_admin";

    /** The API is closed until this property is true */
    public static final String ENABLED = "easy.adminapi.enabled";

    /** All addresses start with this, below the address of the web application adminapi */
    protected static final String BASE_PATH = "/easy";

    protected static final int MAX_PAGE_SIZE = 100;

    private static final Logger LOG = LoggerFactory.getLogger(AbstractEasyAdminApiController.class);

    private static final String SCOPE_PREFIX = "SCOPE_";
    private static final int MAX_LENGTH = 255;

    @Resource
    private ConfigurationService configurationService;

    /**
     * Refuses the call if the API is switched off, or if the access token does not have the scope. Spring calls this before each
     * method of a controller, so a new method can't forget it.
     *
     * @param request the request. Only GET and HEAD are for readers
     */
    @ModelAttribute
    public void checkAccess(final HttpServletRequest request) {
        if (!configurationService.getConfiguration().getBoolean(ENABLED, false)) {
            throw new EasyAdminApiForbiddenException("The Admin API of the Easy Extension Framework is switched off.");
        }
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        final Set<String> authorities = null == authentication || !authentication.isAuthenticated() ? Set.of()
                : authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        final boolean reads = HttpMethod.GET.matches(request.getMethod()) || HttpMethod.HEAD.matches(request.getMethod());
        final boolean hasScope = authorities.contains(SCOPE_PREFIX + SCOPE_ADMIN) || reads && authorities.contains(SCOPE_PREFIX + SCOPE_VIEWER);
        if (!hasScope || !authorities.contains(EasyConsoleRoles.ADMIN)) {
            throw new EasyAdminApiForbiddenException("The access token needs the scope '" + (reads ? SCOPE_VIEWER + "' or '" + SCOPE_ADMIN : SCOPE_ADMIN)
                    + "', and its user or client must be an administrator.");
        }
    }

    /**
     * @param request the request
     * @param eventId the id of the event that the request has started
     * @return the answer with the address of the event
     */
    protected static ResponseEntity<StartedEventData> started(final HttpServletRequest request, final String eventId) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // A client that signs in as itself has no user, so the event does not show it
        LOG.info("Event '{}' was started over the Admin API by '{}'.", eventId, null == authentication ? null : authentication.getName());
        // Without the host, because the client can send any name for it
        return ResponseEntity.accepted().header(HttpHeaders.LOCATION, request.getContextPath() + BASE_PATH + "/events/" + eventId)
                .body(new StartedEventData(eventId, "RUNNING"));
    }

    /**
     * Refuses texts that no code or id can have, before they get into queries and logs.
     *
     * @param name  what the text is, for the message
     * @param value the text
     */
    protected static void checkIdentifier(final String name, final String value) {
        if (StringUtils.isBlank(value) || value.length() > MAX_LENGTH || value.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("The " + name + " is empty, too long or has characters that are not allowed.");
        }
    }

    protected static void checkPage(final int page, final int pageSize) {
        if (page < 0 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("'page' must be 0 or more, and 'pageSize' from 1 to " + MAX_PAGE_SIZE + ".");
        }
    }

    @ExceptionHandler
    ResponseEntity<ErrorListData> handle(final EasyAdminApiForbiddenException exception) {
        return refuse(HttpStatus.FORBIDDEN, "ForbiddenError", exception.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<ErrorListData> handle(final IllegalArgumentException exception) {
        return refuse(HttpStatus.BAD_REQUEST, "BadRequestError", exception.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<ErrorListData> handle(final ServletRequestBindingException exception) {
        return refuse(HttpStatus.BAD_REQUEST, "BadRequestError", "A parameter is missing.");
    }

    @ExceptionHandler
    ResponseEntity<ErrorListData> handle(final TypeMismatchException exception) {
        return refuse(HttpStatus.BAD_REQUEST, "BadRequestError", "A parameter has a wrong value.");
    }

    @ExceptionHandler
    ResponseEntity<ErrorListData> handle(final HttpMessageNotReadableException exception) {
        // The message of the exception can have a part of the body, and so a secret
        final Throwable unknownField = ExceptionUtils.throwableOfType(exception, StrictRequest.UnknownFieldException.class);
        return refuse(HttpStatus.BAD_REQUEST, "BadRequestError", null == unknownField ? "The body is not valid JSON for this request." : unknownField.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<ErrorListData> handle(final HttpMediaTypeNotSupportedException exception) {
        return refuse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UnsupportedMediaTypeError", "The body must have the content type 'application/json'.");
    }

    @ExceptionHandler
    ResponseEntity<ErrorListData> handle(final UnknownIdentifierException exception) {
        return refuse(HttpStatus.NOT_FOUND, "NotFoundError", exception.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<ErrorListData> handle(final ItemLockedForProcessingException exception) {
        return refuse(HttpStatus.CONFLICT, "ConflictError", exception.getMessage());
    }

    @ExceptionHandler({ValidationException.class, EasyCoreException.class})
    ResponseEntity<ErrorListData> handleRefusal(final Exception exception) {
        return refuse(HttpStatus.UNPROCESSABLE_ENTITY, "ValidationError", exception.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<ErrorListData> handle(final ModelSavingException exception) {
        // For example a release that the Git server does not have
        final Throwable reason = ExceptionUtils.throwableOfType(exception, InterceptorException.class);
        if (null == reason) {
            return this.handle((Exception) exception);
        }
        // SAP Commerce puts the class of the interceptor before the reason
        return refuse(HttpStatus.UNPROCESSABLE_ENTITY, "ValidationError", reason.getMessage().replaceFirst("^\\[[^]]*]:", ""));
    }

    @ExceptionHandler
    ResponseEntity<ErrorListData> handle(final Exception exception) {
        LOG.error("A request to the Admin API has failed.", exception);
        return answer(HttpStatus.INTERNAL_SERVER_ERROR, "SystemError", "An unexpected error has occurred. The reason is in the log of the server.");
    }

    private static ResponseEntity<ErrorListData> refuse(final HttpStatus status, final String type, final String message) {
        final String visibleMessage = EasySecrets.hideInUrls(message);
        LOG.warn("A request to the Admin API was refused with the status {}: {}", status.value(), visibleMessage);
        return answer(status, type, visibleMessage);
    }

    private static ResponseEntity<ErrorListData> answer(final HttpStatus status, final String type, final String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(ErrorListData.of(type, message));
    }
}
