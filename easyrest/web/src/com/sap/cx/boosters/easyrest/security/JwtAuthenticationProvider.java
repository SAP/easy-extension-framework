/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.security;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.sap.cx.boosters.easy.core.auth.jwt.utils.EasyJwt;
import com.sap.cx.boosters.easy.core.auth.jwt.EasyLoginService;

import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.search.restriction.SearchRestrictionService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.session.SessionService;
import de.hybris.platform.servicelayer.user.UserService;

public class JwtAuthenticationProvider implements AuthenticationProvider {

    private static final String NOT_VALID = "Invalid token";
    private static final String ROLE_EMPLOYEEGROUP = "ROLE_EMPLOYEEGROUP";

    private ConfigurationService configurationService;
    private SessionService sessionService;
    private UserService userService;
    private FlexibleSearchService flexibleSearchService;
    private SearchRestrictionService searchRestrictionService;
    private EasyLoginService easyLoginService;

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {

    	final EasyJwt jwt = getEasyLoginService().generateEasyJwtFromString((String) authentication.getCredentials());
    	if(!jwt.isValid())
    	{
    		throw new BadCredentialsException(NOT_VALID);
    	}
    	
        final String userId = jwt.getClaims().get("uid");  
        final List<SimpleGrantedAuthority> authList = new ArrayList<>();

        //set session user
        final UserModel currentUserModel = getUserService().getUserForUID(userId);
        getUserService().setCurrentUser(currentUserModel);

        if (!getUserService().isAdmin(currentUserModel) && currentUserModel instanceof EmployeeModel) {      	            
            authList.add(new SimpleGrantedAuthority(ROLE_EMPLOYEEGROUP));
        }

        final JwtAuthenticationToken successfulAuthentication = new JwtAuthenticationToken(userId, authentication.getCredentials(), authList);
        successfulAuthentication.setAuthenticated(true);
        successfulAuthentication.setDetails(authentication.getDetails());
        return successfulAuthentication;
    }
    
    @Override
    public boolean supports(Class<?> authentication) {
        return (JwtAuthenticationToken.class.isAssignableFrom(authentication));
    }

    public ConfigurationService getConfigurationService() {
        return configurationService;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public SessionService getSessionService() {
		return sessionService;
	}

	public void setSessionService(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    public UserService getUserService() {
        return userService;
    }

    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    public FlexibleSearchService getFlexibleSearchService() {
        return flexibleSearchService;
    }

    public void setFlexibleSearchService(FlexibleSearchService flexibleSearchService) {
        this.flexibleSearchService = flexibleSearchService;
    }

    public SearchRestrictionService getSearchRestrictionService() {
        return searchRestrictionService;
    }

    public void setSearchRestrictionService(SearchRestrictionService searchRestrictionService) {
        this.searchRestrictionService = searchRestrictionService;
    }

	public EasyLoginService getEasyLoginService() {
		return easyLoginService;
	}

	public void setEasyLoginService(final EasyLoginService easyLoginService) {
		this.easyLoginService = easyLoginService;
	}
}
