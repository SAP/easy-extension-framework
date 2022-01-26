package com.sap.cx.boosters.easyrest.util.http;

import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.configuration.Configuration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.util.Map;

import static com.sap.cx.boosters.easyrest.constants.EasyRestConstants.DEFAULT_EASY_REST_HTTP_CACHE;
import static com.sap.cx.boosters.easyrest.constants.EasyRestConstants.EASY_REST_HTTP_CACHE;

@Component
@RequestScope
public class ResponseHandler {

    @Autowired
    private ConfigurationService configurationService;

    public ResponseEntity<String> getResponse(EasyRestModel easyrest, EasyRestResponse easyRestResponse) {
        return ResponseEntity.status(easyRestResponse.getResponseCode())
                             .headers(getResponseHeaders(easyrest, easyRestResponse))
                             .body(easyRestResponse.getBody());
    }

    private HttpHeaders getResponseHeaders(EasyRestModel easyrest, EasyRestResponse easyRestResponse) {
        HttpHeaders responseHttpHeaders = new HttpHeaders();
        final Map<String, Object> responseMap = easyRestResponse.toMap();

        //set content type
        responseHttpHeaders.set(HttpHeaders.CONTENT_TYPE, easyrest.getContentTypeText());
        // set cache control
        responseHttpHeaders.setCacheControl(getResponseCacheControl());

        //set custom header
        @SuppressWarnings("unchecked")
        Map<String, String> responseHeaders = (Map<String, String>) responseMap.get("headers");
        if (responseHeaders != null) {
            for (var entry : responseHeaders.entrySet()) {
                responseHttpHeaders.set(entry.getKey(), entry.getValue());
            }
        }

        return responseHttpHeaders;
    }

    private String getResponseCacheControl() {
        final Configuration configuration = configurationService.getConfiguration();
        if (configuration.containsKey(EASY_REST_HTTP_CACHE)) {
            return configuration.getString(EASY_REST_HTTP_CACHE);
        } else {
            return DEFAULT_EASY_REST_HTTP_CACHE;
        }
    }

    public ConfigurationService getConfigurationService() {
        return configurationService;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}
