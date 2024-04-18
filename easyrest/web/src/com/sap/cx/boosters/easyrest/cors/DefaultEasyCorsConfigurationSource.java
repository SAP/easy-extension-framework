package com.sap.cx.boosters.easyrest.cors;

import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import de.hybris.platform.core.cors.converter.ConfigPropertiesToCorsConfigurationConverter;
import de.hybris.platform.core.cors.exception.MissingDefaultCorsConfigurationException;
import de.hybris.platform.core.cors.web.DefaultCorsConfigurationSource;
import de.hybris.platform.util.localization.Localization;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.log4j.Logger;
import org.springframework.web.cors.CorsConfiguration;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public class DefaultEasyCorsConfigurationSource extends DefaultCorsConfigurationSource {

    private static final Logger LOG = Logger.getLogger(DefaultEasyCorsConfigurationSource.class);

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
        CorsConfiguration corsConfiguration = this.getEasyRestCorsConfiguration(contextName, this.easyRestRequestHandler.getEasyRest());

        //Fallback Parent (first search on context 'easyrest' and - as fallback - 'default')
        return corsConfiguration != null ? corsConfiguration : super.getCorsConfiguration(request);
    }

    protected CorsConfiguration getEasyRestCorsConfiguration(String context, EasyRestModel easyRestModel) {
        return easyRestModel != null ? getEasyRestGroupCorsConfiguration(context, easyRestModel.getEasyRestGroup()) : null;
    }
    protected CorsConfiguration getEasyRestGroupCorsConfiguration(String context, EasyRestGroupModel easyRestGroupModel) {
        if(easyRestGroupModel != null) {
            String contextWithServiceGroupName = String.join("-", new String[] {context, easyRestGroupModel.getName().toLowerCase()} );
            Map<String, String> corsConfigurationMap = this.readCorsConfiguration(contextWithServiceGroupName);
            if(!corsConfigurationMap.isEmpty()) {
                return configPropertiesToCorsConfigurationConverter.createCorsConfiguration(contextWithServiceGroupName, corsConfigurationMap);
            }
        }

        //Cors configuration not found
        return null;
    }

}
