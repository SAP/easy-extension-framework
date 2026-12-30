package com.sap.cx.boosters.easyrest.cors;

import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import de.hybris.platform.core.cors.converter.ConfigPropertiesToCorsConfigurationConverter;
import de.hybris.platform.core.cors.web.DefaultCorsConfigurationSource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsUtils;

import java.util.Map;

public class DefaultEasyCorsConfigurationSource extends DefaultCorsConfigurationSource {

    private EasyRestRequestHandler easyRestRequestHandler;

    private ConfigPropertiesToCorsConfigurationConverter configPropertiesToCorsConfigurationConverter;

    public void setRequestHandler(EasyRestRequestHandler easyRestRequestHandler) {
        this.easyRestRequestHandler = easyRestRequestHandler;
    }

    @Override
    public void setConfigPropertiesToCorsConfigurationConverter(ConfigPropertiesToCorsConfigurationConverter configPropertiesToCorsConfigurationConverter) {
        this.configPropertiesToCorsConfigurationConverter = configPropertiesToCorsConfigurationConverter;
        super.setConfigPropertiesToCorsConfigurationConverter(configPropertiesToCorsConfigurationConverter);
    }

    public CorsConfiguration getCorsConfiguration(HttpServletRequest request) {
        String contextName = this.extractContextName(request);
        CorsConfiguration corsConfiguration = this.getEasyRestCorsConfiguration(contextName, this.getRequestedEasyRest(request));

        //Fallback Parent (first search on context 'easyrest' and - as fallback - 'default')
        return corsConfiguration != null ? corsConfiguration : super.getCorsConfiguration(request);
    }

    /**
     * Gets the service that the request is about. For the question of a browser before the real call (preflight), this is
     * the service of the method that the browser wants to use.
     *
     * @param request the request
     * @return the service, or null if there is none
     */
    protected EasyRestModel getRequestedEasyRest(final HttpServletRequest request) {
        if (CorsUtils.isPreFlightRequest(request)) {
            return this.easyRestRequestHandler.getEasyRestForMethod(request.getHeader(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD));
        }
        return this.easyRestRequestHandler.getEasyRest();
    }

    protected CorsConfiguration getEasyRestCorsConfiguration(String context, EasyRestModel easyRestModel) {
        return easyRestModel != null ? getEasyRestGroupCorsConfiguration(context, easyRestModel.getEasyRestGroup()) : null;
    }
    protected CorsConfiguration getEasyRestGroupCorsConfiguration(String context, EasyRestGroupModel easyRestGroupModel) {
        if(easyRestGroupModel != null) {
            String contextWithServiceGroupName = String.join("-", context, easyRestGroupModel.getName().toLowerCase());
            Map<String, String> corsConfigurationMap = this.readCorsConfiguration(contextWithServiceGroupName);
            if(!corsConfigurationMap.isEmpty()) {
                return configPropertiesToCorsConfigurationConverter.createCorsConfiguration(contextWithServiceGroupName, corsConfigurationMap);
            }
        }

        //Cors configuration not found
        return null;
    }

}
