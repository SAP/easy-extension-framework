/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.security;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sap.cx.boosters.easy.core.easytype.utils.EasyJwt;
import com.sap.cx.boosters.easy.core.service.EasyLoginService;

import de.hybris.platform.catalog.model.CatalogVersionModel;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.search.restriction.SearchRestrictionService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.search.SearchResult;
import de.hybris.platform.servicelayer.session.SessionExecutionBody;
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
        	final Collection<Long> catalogVersionPks = getCatalogVersionPks(jwt.getClaims().get("catalogversions"));
            final FlexibleSearchQuery query = new FlexibleSearchQuery("select {pk} from {catalogversion} where {pk} in (?pks)");
            query.addQueryParameter("pks", catalogVersionPks);

            final SearchResult<CatalogVersionModel> searchResult = getSessionService().executeInLocalView(new SessionExecutionBody() {

                        @Override
                        public Object execute() {
                            try {
                            	getSearchRestrictionService().disableSearchRestrictions();
                                return getFlexibleSearchService().search(query);
                            } finally {
                            	getSearchRestrictionService().enableSearchRestrictions();
                            }
                        }

                    });
            getSessionService().setAttribute("catalogversions", searchResult.getResult());
            
            authList.add(new SimpleGrantedAuthority(ROLE_EMPLOYEEGROUP));
        }

        final JwtAuthenticationToken successfulAuthentication = new JwtAuthenticationToken(userId, authentication.getCredentials(), authList);
        successfulAuthentication.setAuthenticated(true);
        successfulAuthentication.setDetails(authentication.getDetails());
        return successfulAuthentication;
    }

    private static Collection<Long> getCatalogVersionPks(String catalogVersions) 
    {
        return new Gson().fromJson(catalogVersions, new TypeToken<Collection<Long>>() {}.getType());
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
