package com.sap.cx.boosters.easyrest.cache;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import de.hybris.platform.regioncache.key.CacheKey;
import de.hybris.platform.regioncache.key.CacheUnitValueType;

import java.util.Map;
import java.util.Objects;

public class EastRestResponseCacheKey  {

    private EasyRestContext context;

    public EastRestResponseCacheKey(EasyRestContext context) {
        this.context = context;
    }

    public String getKey() {
        return toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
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
        for(String key : params.keySet()) {
            str.append(key).append(":").append(params.get(key)).append("#");
        }
        return str.toString();
    }
}
