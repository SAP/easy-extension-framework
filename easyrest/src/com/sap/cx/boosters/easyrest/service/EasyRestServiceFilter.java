package com.sap.cx.boosters.easyrest.service;

import com.sap.cx.boosters.easyrest.enums.EndpointType;

import java.util.function.Predicate;

/**
 * Filters Easy Rest service in context.
 */
public interface EasyRestServiceFilter extends Predicate<EndpointType> {

}
