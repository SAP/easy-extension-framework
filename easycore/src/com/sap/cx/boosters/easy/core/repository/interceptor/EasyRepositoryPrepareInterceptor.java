/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.interceptor;

import com.sap.cx.boosters.easy.core.helper.EasyHelper;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.PrepareInterceptor;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The interceptor to set the location of the repository.
 */
public class EasyRepositoryPrepareInterceptor implements PrepareInterceptor<EasyRepositoryModel> {

    /**
     * The logger constant for {@link EasyRepositoryPrepareInterceptor}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyRepositoryPrepareInterceptor.class);

    /**
     * The instance of {@link EasyHelper}
     */
    private EasyHelper easyHelper;

    @Override
    public void onPrepare(final EasyRepositoryModel repository, final InterceptorContext ctx) {
        if (StringUtils.isBlank(repository.getLocation())) {
            LOG.info("Repository location is blank. Setting it...");
            repository.setLocation(String.format("/%s", easyHelper.sanitize(repository.getCode())));
            LOG.info("Repository location is updated to '{}'", repository.getLocation());
        }
    }

    /**
     * Sets easy core helper.
     *
     * @param easyHelper the easy core helper
     */
    public void setEasyHelper(final EasyHelper easyHelper) {
        this.easyHelper = easyHelper;
    }

}
