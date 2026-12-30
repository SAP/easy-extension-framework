/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.jwt.authentication;

import com.sap.cx.boosters.easy.core.auth.jwt.EasyLoginService;
import com.sap.cx.boosters.easy.core.auth.jwt.utils.EasyJwt;
import de.hybris.platform.core.model.security.PrincipalGroupModel;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Set;

public class JwtAuthenticationProvider implements AuthenticationProvider {

    private static final String NOT_VALID = "Invalid token";
    private static final String MISSING_USER_CLAIM = "JWT token does not contain a valid user identifier claim (uid/sub)";
    private static final String USER_NOT_FOUND = "User not found for the provided token";
    private static final String USER_DISABLED = "User of the provided token may not sign in";
    private static final String CLAIM_UID = "uid";
    private static final String CLAIM_SUB = "sub";
    private static final String ROLE_PREFIX = "ROLE_";

    private UserService userService;
    private EasyLoginService easyLoginService;

    @Override
    public Authentication authenticate(final Authentication authentication) throws AuthenticationException {

        final EasyJwt jwt = getEasyLoginService().generateEasyJwtFromString((String) authentication.getCredentials());
        if (!jwt.isValid()) {
            throw new BadCredentialsException(NOT_VALID);
        }

        final String userId = jwt.getClaims().getOrDefault(CLAIM_UID, jwt.getClaims().get(CLAIM_SUB));
        if (userId == null || userId.isBlank()) {
            throw new BadCredentialsException(MISSING_USER_CLAIM);
        }

        final UserModel currentUser;
        try {
            currentUser = getUserService().getUserForUID(userId);
        } catch (final UnknownIdentifierException e) {
            throw new BadCredentialsException(USER_NOT_FOUND, e);
        }

        if (currentUser.isLoginDisabled() || isDeactivated(currentUser)) {
            throw new BadCredentialsException(USER_DISABLED);
        }

        getUserService().setCurrentUser(currentUser);

        final JwtAuthenticationToken successfulAuthentication = new JwtAuthenticationToken(
                userId, authentication.getCredentials(), getAuthListForUser(currentUser));
        successfulAuthentication.setDetails(authentication.getDetails());
        return successfulAuthentication;
    }

    private static boolean isDeactivated(final UserModel user) {
        return user.getDeactivationDate() != null && !user.getDeactivationDate().after(new Date());
    }

    private List<SimpleGrantedAuthority> getAuthListForUser(final UserModel currentUser) {
        final Set<? extends PrincipalGroupModel> groups = currentUser.getAllGroups();
        if (groups == null || groups.isEmpty()) {
            return Collections.emptyList();
        }
        return groups.stream()
                .filter(group -> group.getUid() != null)
                .map(this::getAuthorityForGroup)
                .toList();
    }

    private SimpleGrantedAuthority getAuthorityForGroup(final PrincipalGroupModel principalGroup) {
        return new SimpleGrantedAuthority(ROLE_PREFIX + principalGroup.getUid().toUpperCase());
    }

    @Override
    public boolean supports(final Class<?> authentication) {
        return JwtAuthenticationToken.class.isAssignableFrom(authentication);
    }

    public UserService getUserService() {
        return userService;
    }

    public void setUserService(final UserService userService) {
        this.userService = userService;
    }

    public EasyLoginService getEasyLoginService() {
        return easyLoginService;
    }

    public void setEasyLoginService(final EasyLoginService easyLoginService) {
        this.easyLoginService = easyLoginService;
    }
}
