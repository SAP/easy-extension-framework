/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.interceptor;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestPathMethod;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.ValidateInterceptor;
import org.apache.commons.lang3.StringUtils;

import java.util.Map;

import jakarta.annotation.Resource;

public class EasyRestValidateInterceptor implements ValidateInterceptor<EasyRestModel> {

    @Resource
    private EasyRestService easyRestService;

    @Override
    public void onValidate(EasyRestModel easyRestModel, InterceptorContext ctx) throws InterceptorException {

        if (StringUtils.isNotBlank(easyRestModel.getSwaggerParameters())
              && !easyRestService.isValidJSON(easyRestModel.getSwaggerParameters())) {
            throw new InterceptorException("Swagger Parameters is not a valid JSON format");
        }
        if (StringUtils.isNotBlank(easyRestModel.getSwaggerRequestBody())
              && !easyRestService.isValidJSON(easyRestModel.getSwaggerRequestBody())) {
            throw new InterceptorException("Swagger Request body is not a valid JSON format");
        }
        if (StringUtils.isNotBlank(easyRestModel.getSwaggerResponses())
              && !easyRestService.isValidJSON(easyRestModel.getSwaggerResponses())) {
            throw new InterceptorException("Swagger Responses is not a valid JSON format");
        }

        if (null != easyRestModel.getAuthenticationMethod()
              && !AuthenticationMethod.NONE.equals(easyRestModel.getAuthenticationMethod()) && !easyRestModel.isSsl()) {
            throw new InterceptorException("Authentication is not supported without SSL.");
        }

        if(StringUtils.isNotBlank(easyRestModel.getSecret()) && !easyRestModel.isSsl()) {
            throw new InterceptorException("Webhook secret is not supported without SSL.");
        }
        
        checkForDuplicatePaths(easyRestModel, ctx);
    }
    
    private void checkForDuplicatePaths(final EasyRestModel easyRestModel, final InterceptorContext ctx) throws InterceptorException {
        final boolean isNewModel = ctx.isNew(easyRestModel);
        final String sanitizedPath = easyRestModel.getPath().replaceAll("[{}]", "");
        final Map<EasyRestPathMethod, Map<String, String>> existingEasyRestsByPath = easyRestService.getEasyRestsByPath(sanitizedPath);
        
        for(final EasyRestPathMethod easyRestMatchingMethod :  existingEasyRestsByPath.keySet()) {
        	if(isNewModel) {
            	if(easyRestModel.getMethod().equals(easyRestMatchingMethod.getMethod())) {
            		throw new InterceptorException("Path and HTTPMethod is already in use");
            	}	
        	} else {

            	if(!easyRestModel.getPk().equals(easyRestMatchingMethod.getPk()) && easyRestModel.getMethod().equals(easyRestMatchingMethod.getMethod())) {
            		throw new InterceptorException("Path and HTTPMethod is already in use");
            	}            	
        	}
        }    	
    }
}
