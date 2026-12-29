/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.hac.config;

import com.sap.cx.boosters.easy.core.security.EasyConsoleRoleInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.handler.MappedInterceptor;

/**
 * Adds the role check to the servlet context of the administration console, which scans this package.
 */
@Configuration
public class EasyConsoleConfiguration {

    /**
     * Each handler mapping of the servlet picks up beans of this type.
     *
     * @return the interceptor for all paths. It only checks the Easy controllers.
     */
    @Bean
    public MappedInterceptor easyConsoleRoleInterceptor() {
        return new MappedInterceptor(new String[]{"/**"}, new EasyConsoleRoleInterceptor());
    }
}
