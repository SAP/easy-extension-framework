/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.cache;

import com.sap.cx.boosters.easyrest.EasyRestContext;

import java.util.Map;
import java.util.Objects;

public class EastRestResponseCacheKey  {

    private final EasyRestContext context;

    public EastRestResponseCacheKey(EasyRestContext context) {
        this.context = context;
    }

    public String getKey() {
        return toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        EastRestResponseCacheKey that = (EastRestResponseCacheKey) o;
        return context.equals(that.context);
    }

    @Override
    public int hashCode() {
        return Objects.hash(context);
    }

    @Override
    public String toString() {
        StringBuilder str = new StringBuilder();
        str.append(context.getEasyRest().getName()).append("#");
        Map<String, String> params = context.getParameters();
        for(Map.Entry<String, String> entry : params.entrySet()) {
            str.append(entry.getKey()).append(":").append(entry.getValue()).append("#");
        }
        return str.toString();
    }
}
