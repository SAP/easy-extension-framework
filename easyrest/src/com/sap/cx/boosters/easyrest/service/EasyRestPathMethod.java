package com.sap.cx.boosters.easyrest.service;

import com.google.common.base.MoreObjects;
import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import de.hybris.platform.core.PK;

import java.util.Objects;

public class EasyRestPathMethod {
    private final HTTPMethods method;

    private final EndpointType endpointType;
    private final PK pk;

    public EasyRestPathMethod(HTTPMethods method, EndpointType endpointType, PK pk) {
        this.method = method;
        this.endpointType = endpointType;
        this.pk = pk;
    }

    /**
     * @return the methods
     */
    public HTTPMethods getMethod() {
        return method;
    }

    /**
     * @return the endpointType
     */
    public EndpointType getEndpointType() {
        return endpointType;
    }

    /**
     * @return the pk
     */
    public PK getPk() {
        return pk;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        EasyRestPathMethod that = (EasyRestPathMethod) o;
        return Objects.equals(method, that.method)
                && Objects.equals(endpointType, that.endpointType)
                && Objects.equals(pk, that.pk);
    }

    @Override
    public int hashCode() {
        return Objects.hash(method, endpointType, pk);
    }

    public String toString() {
        return MoreObjects.toStringHelper(this)
                .add("method", method)
                .add("endpointType", endpointType)
                .add("pk", pk)
                .toString();
    }

}
