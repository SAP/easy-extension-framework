/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.interceptor;

import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.PrepareInterceptor;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The type Repository prepare interceptor.
 */
public class EasyRepositoryPrepareInterceptor implements PrepareInterceptor<EasyRepositoryModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRepositoryPrepareInterceptor.class);

    private EasyCoreHelper easyCoreHelper;

    @Override
    public void onPrepare(EasyRepositoryModel repository, InterceptorContext ctx) throws InterceptorException {
        if (StringUtils.isBlank(repository.getLocation())) {
            repository.setLocation(String.format("/%s", easyCoreHelper.sanitize(repository.getCode())));
        }
    }

    /**
     * Sets easy core helper.
     *
     * @param easyCoreHelper the easy core helper
     */
    public void setEasyCoreHelper(EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }

}
