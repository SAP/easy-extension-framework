/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest;

import java.io.InputStream;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public class EasyRestResponse implements Serializable {

    private Integer code;

    private final AtomicReference<Object> body = new AtomicReference<>();

    private Map<String, String> headers;

    private transient InputStream stream;

    public Integer getResponseCode() {
        return code;
    }

    public void setResponseCode(Integer code) {
        this.code = code;
    }

    public Object getBody() {
        return body.get();
    }

    public void setBody(Object body) {
        this.body.set(body);
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<String, String> headers) {
        this.headers = headers;
    }

    public void setStream(InputStream stream) {
        this.stream = stream;
    }

    public InputStream getStream() {
        return stream;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("headers", headers);
        map.put("body", body.get());
        map.put("responseCode", code);
        map.put("stream", stream);
        return map;
    }

    @Override
    public String toString() {
        return "EasyRestResponse{" +
                "code=" + code +
                ", body='" + body.get() + '\'' +
                '}';
    }
}
