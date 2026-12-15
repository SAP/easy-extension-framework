package com.sap.cx.boosters.easy.easybackoffice.web.authentication;

import com.sap.cx.boosters.easy.core.auth.jwt.EasyLoginService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.authentication.logout.SimpleUrlLogoutSuccessHandler;

import java.io.IOException;
import java.lang.reflect.Field;


public class EasyBackofficeLogoutSuccessHandler extends SimpleUrlLogoutSuccessHandler
        implements ApplicationContextAware, InitializingBean, LogoutSuccessHandler {

    private static final Logger LOG = LoggerFactory.getLogger(EasyBackofficeLogoutSuccessHandler.class);

    private ApplicationContext applicationContext;
    private EasyLoginService easyLoginService;

    @Override
    public void onLogoutSuccess(final HttpServletRequest request, final HttpServletResponse response,
                                final Authentication authentication) throws IOException, ServletException {
        // Delete the JWT Token cookie if exists
        final Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (final Cookie value : cookies) {
                if ("jwtToken-backoffice".equals(value.getName())) {
                    easyLoginService.addJwtToBlacklist(value.getValue());

                    final Cookie cookie = new Cookie("jwtToken-backoffice", "");
                    cookie.setMaxAge(0);
                    cookie.setPath("/");
                    cookie.setHttpOnly(true);
                    cookie.setSecure(true);
                    response.addCookie(cookie);
                }
            }
        }

        super.handle(request, response, authentication);
    }

    @Override
    public void setApplicationContext(@NonNull final ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }

    public void setEasyLoginService(final EasyLoginService easyLoginService) {
        this.easyLoginService = easyLoginService;
    }

    @Override
    public void afterPropertiesSet() {
        final FilterChainProxy filterChain = (FilterChainProxy) applicationContext.getBean("springSecurityFilterChain");
        filterChain.getFilterChains().stream().flatMap(fc -> fc.getFilters().stream()).filter(LogoutFilter.class::isInstance)
                .findFirst().ifPresent(filter -> {
                    final LogoutFilter logoutFilter = (LogoutFilter) filter;

                    try {
                        final Field privateField = LogoutFilter.class.getDeclaredField("logoutSuccessHandler");
                        privateField.setAccessible(true);
                        privateField.set(logoutFilter, this);
                    } catch (final NoSuchFieldException e) {
                        LOG.error("LogoutSuccessHandler overwrite is failed - no such field", e);
                    } catch (final SecurityException e) {
                        LOG.error("LogoutSuccessHandler overwrite is failed - security", e);
                    } catch (final IllegalArgumentException e) {
                        LOG.error("LogoutSuccessHandler overwrite is failed - illegal argument", e);
                    } catch (final IllegalAccessException e) {
                        LOG.error("LogoutSuccessHandler overwrite is failed - illegal access", e);
                    }
                });
    }
}
