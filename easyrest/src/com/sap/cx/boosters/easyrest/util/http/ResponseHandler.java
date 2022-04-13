package com.sap.cx.boosters.easyrest.util.http;

import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import javax.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.util.Map;

@Component
@RequestScope
public class ResponseHandler {

    public Object getResponse(EasyRestModel easyrest, EasyRestResponse easyRestResponse) {
        if(easyRestResponse.getStream() != null) {
            responseMetadataForStreaming(easyrest, easyRestResponse);
            final StreamingResponseBody srb = out -> {
              final InputStream in = easyRestResponse.getStream();
              in.transferTo(out);
            };
            return srb;
        } else {
            return ResponseEntity.status(easyRestResponse.getResponseCode())
                    .headers(getResponseHeaders(easyrest, easyRestResponse))
                    .body(easyRestResponse.getBody());
        }
    }

    private HttpHeaders getResponseHeaders(EasyRestModel easyrest, EasyRestResponse easyRestResponse) {
        HttpHeaders responseHttpHeaders = new HttpHeaders();
        final Map<String, Object> responseMap = easyRestResponse.toMap();

        //set content type
        responseHttpHeaders.set(HttpHeaders.CONTENT_TYPE, easyrest.getContentTypeText());
        // set cache control
        responseHttpHeaders.setCacheControl(easyrest.getCacheControlConfiguration());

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

    private void responseMetadataForStreaming(EasyRestModel easyrest, EasyRestResponse easyRestResponse) {
        final HttpServletResponse response = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getResponse();
        response.setStatus(easyRestResponse.getResponseCode());
        final Map<String, Object> responseMap = easyRestResponse.toMap();

        //set content type
        response.addHeader(HttpHeaders.CONTENT_TYPE, easyrest.getContentTypeText());
        // set cache control
        response.addHeader(HttpHeaders.CACHE_CONTROL, easyrest.getCacheControlConfiguration());

        //set custom header
        @SuppressWarnings("unchecked")
        Map<String, String> responseHeaders = (Map<String, String>) responseMap.get("headers");
        if (responseHeaders != null) {
            for (var entry : responseHeaders.entrySet()) {
                response.addHeader(entry.getKey(), entry.getValue());
            }
        }
    }
}
