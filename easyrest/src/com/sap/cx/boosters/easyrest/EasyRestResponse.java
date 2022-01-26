package com.sap.cx.boosters.easyrest;

import java.util.HashMap;
import java.util.Map;

public class EasyRestResponse {

    private Integer code;

    private String body;

    public EasyRestResponse() {
    }

    public Integer getResponseCode() {
        return code;
    }

    public void setResponseCode(Integer code) {
        this.code = code;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("body", body);
        map.put("responseCode", code);
        return map;
    }
}
