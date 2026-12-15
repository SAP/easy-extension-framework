/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.cronjob.interceptor;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.exception.EasyCronJobValidationFailedInterceptorException;
import com.sap.cx.boosters.easy.core.model.EasyCronJobModel;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.ValidateInterceptor;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;


public class EasyCronJobValidateInterceptor implements ValidateInterceptor<EasyCronJobModel> {

    public void onValidate(final EasyCronJobModel easyCronJob, final InterceptorContext ctx) throws InterceptorException {
        final String jsonConfiguration = easyCronJob.getConfiguration();

        if (StringUtils.isNotBlank(jsonConfiguration)) {
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> configurations;
            try {

                configurations = mapper.readValue(jsonConfiguration, mapper.getTypeFactory().constructParametricType(LinkedHashMap.class, String.class, Object.class));
                if (MapUtils.isEmpty(configurations)) {
                    throw new EasyCronJobValidationFailedInterceptorException(
                            "EasyCronjob.configuration couldn't be converted into a configuration object");
                }
            } catch (final JsonProcessingException jsonException) {
                throw new EasyCronJobValidationFailedInterceptorException("EasyCronjob.configuration is not have a valid JSON format",
                        jsonException);
            }
        }

    }
}
