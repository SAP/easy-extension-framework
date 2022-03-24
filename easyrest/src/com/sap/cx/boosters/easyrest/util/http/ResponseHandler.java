package com.sap.cx.boosters.easyrest.util.http;

import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

@Component
@RequestScope
public class ResponseHandler {

    public ResponseEntity getResponse(EasyRestModel easyrest, EasyRestResponse easyRestResponse) {
        if(easyRestResponse.getStream() != null) {
            HttpHeaders headers = getResponseHeaders(easyrest, easyRestResponse);
            final StreamingResponseBody srb = out -> {
              final InputStream in = easyRestResponse.getStream();
              in.transferTo(out);
            };
            return new ResponseEntity(srb, headers, easyRestResponse.getResponseCode());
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
}
