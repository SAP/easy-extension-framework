/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.jwt.authentication;

import com.sap.cx.boosters.easy.core.auth.jwt.utils.EasyJwt;
import com.sap.cx.boosters.easy.core.auth.jwt.EasyLoginService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
class JwtAuthenticationProviderTest {

    private final JwtAuthenticationProvider provider = new JwtAuthenticationProvider();
    private final UserService userService = mock(UserService.class);
    private final UserModel user = mock(UserModel.class);
    private final JwtAuthenticationToken token = new JwtAuthenticationToken("buyer", "token", List.of());

    @BeforeEach
    void setUp() {
        final EasyJwt jwt = mock(EasyJwt.class);
        when(jwt.isValid()).thenReturn(true);
        when(jwt.getClaims()).thenReturn(Map.of("uid", "buyer"));
        final EasyLoginService loginService = mock(EasyLoginService.class);
        when(loginService.generateEasyJwtFromString("token")).thenReturn(jwt);
        when(userService.getUserForUID("buyer")).thenReturn(user);
        when(user.getAllGroups()).thenReturn(Set.of());
        provider.setEasyLoginService(loginService);
        provider.setUserService(userService);
    }

    @Test
    void authenticate_activeUser_signsIn() {
        when(user.getDeactivationDate()).thenReturn(Date.from(Instant.now().plusSeconds(3600)));

        assertEquals("buyer", provider.authenticate(token).getName());
        verify(userService).setCurrentUser(user);
    }

    @Test
    void authenticate_userWithoutLogin_isRefused() {
        when(user.isLoginDisabled()).thenReturn(true);

        assertRefused();
    }

    @Test
    void authenticate_deactivatedUser_isRefused() {
        when(user.getDeactivationDate()).thenReturn(Date.from(Instant.now().minusSeconds(1)));

        assertRefused();
    }

    private void assertRefused() {
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(token));
        verify(userService, never()).setCurrentUser(any());
    }
}
