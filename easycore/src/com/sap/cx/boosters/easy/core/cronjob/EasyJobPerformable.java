/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.cronjob;

import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.model.EasyCronJobModel;
import de.hybris.platform.servicelayer.cronjob.AbstractJobPerformable;
import de.hybris.platform.servicelayer.cronjob.PerformResult;
import groovy.json.JsonSlurper;

import java.util.Map;


public abstract class EasyJobPerformable extends AbstractJobPerformable<EasyCronJobModel> {
    private static final JsonSlurper JSONSLURPER = new JsonSlurper();

    protected abstract PerformResult performInternal(EasyCronJobModel cronJob, Map configuration);

    @Override
    public PerformResult perform(final EasyCronJobModel cronJob) {
        final var configuration = JSONSLURPER.parseText(cronJob.getConfiguration());
        if (!(configuration instanceof Map)) {
            throw new EasySystemException("EasyCronjob.configuration couldn't be converted into a configuration object");
        }

        return performInternal(cronJob, (Map) configuration);
    }

    @Override
    public boolean isAbortable() {
        return true;
    }
}
