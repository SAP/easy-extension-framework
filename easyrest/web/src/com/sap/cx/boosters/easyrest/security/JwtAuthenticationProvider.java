package com.sap.cx.boosters.easyrest.security;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.sap.cx.boosters.easyrest.util.security.JwtUtil;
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
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class JwtAuthenticationProvider implements AuthenticationProvider {

    private ConfigurationService configurationService;
    private SessionService sessionService;
    private UserService userService;
    private FlexibleSearchService flexibleSearchService;
    private SearchRestrictionService searchRestrictionService;
    private static final String NOT_VALID = "Invalid token";
    private static final String ROLE_EMPLOYEEGROUP = "ROLE_EMPLOYEEGROUP";

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {

        //TODO - make publicKeyPath and algorithm part of EasyRest configuration for JWT
        final String publicKeyPath = getConfigurationService().getConfiguration().getString("easyrest.jwt.public.key", "");
        final String algorithm = getConfigurationService().getConfiguration().getString("easyrest.jwt.algorithm", "RSA");

        final DecodedJWT decodedJwt = JwtUtil.getDecodedToken((String)authentication.getCredentials(), publicKeyPath, algorithm);
        if (decodedJwt == null || !JwtUtil.isValidToken(decodedJwt)) {
            //httpServletResponse.sendError(HttpServletResponse.SC_UNAUTHORIZED, NOT_VALID);
            throw new BadCredentialsException(NOT_VALID);
        }

        // Get claim
        final String userId = JwtUtil.getJwtClaim(decodedJwt, "uid");
        final String catalogVersions = JwtUtil.getJwtClaim(decodedJwt, "catalogversions");
        final List<SimpleGrantedAuthority> authList = new ArrayList<>();
        authList.add(new SimpleGrantedAuthority(ROLE_EMPLOYEEGROUP));

        //TODO : List of Authorities to be added to the JwtAuthenticationToken

        //set session user
        final UserModel currentUserModel = userService.getUserForUID(userId);
        userService.setCurrentUser(currentUserModel);

        //TODO : This assumes a claim being present in the token with the name 'catalogversions'  Only applicable when the user is an Employee i.e backoffice usage
        //set catalogversions - required for non-admin user groups to enforce catalogversion based search restrictions
        if(!userService.isAdmin(currentUserModel) && currentUserModel instanceof EmployeeModel) {
            Collection<Long> catalogVersionPks = JwtUtil.getCatalogVersionPks(catalogVersions);
            StringBuilder queryString = new StringBuilder("select {pk} from {catalogversion} where {pk} in (?pks)");
            final FlexibleSearchQuery query = new FlexibleSearchQuery(queryString.toString());
            query.addQueryParameter("pks", catalogVersionPks);

            final SearchResult<CatalogVersionModel> searchResult = sessionService
                    .executeInLocalView(new SessionExecutionBody()
                    {

                        @Override
                        public Object execute()
                        {
                            try
                            {
                                searchRestrictionService.disableSearchRestrictions();
                                return flexibleSearchService.search(query);
                            }
                            finally
                            {
                                searchRestrictionService.enableSearchRestrictions();
                            }
                        }

                    });
            sessionService.setAttribute("catalogversions", searchResult.getResult());
        }

        JwtAuthenticationToken successfulAuthentication = new JwtAuthenticationToken(userId,(String)authentication.getCredentials(),authList);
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
}
