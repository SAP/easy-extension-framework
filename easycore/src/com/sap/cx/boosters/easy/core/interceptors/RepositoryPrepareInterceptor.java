/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.interceptors;

import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.PrepareInterceptor;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.validation.constraints.NotBlank;
import java.io.File;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.UUID;

/**
 * The type Repository prepare interceptor.
 */
public class RepositoryPrepareInterceptor implements PrepareInterceptor<RepositoryModel> {

    private static final Logger LOG = LoggerFactory.getLogger(RepositoryPrepareInterceptor.class);

    private EasyGitService easyGitService;

    @Override
    public void onPrepare(RepositoryModel repository, InterceptorContext ctx) throws InterceptorException {

        if (StringUtils.isBlank(repository.getLocation())) {

            final File repoDir = Paths.get(easyGitService.getEasyExtensionsRootDir(), sanitizeName(repository.getCode())).toFile();

            if (!repoDir.exists()) {
                if (repoDir.mkdirs()) {
                    LOG.debug("Created directories: {}", repoDir.getAbsolutePath());
                }
            }

            repository.setLocation(repoDir.getAbsolutePath());
        }

    }

    private String sanitizeName(@NotBlank final String input) {
        return StringUtils.substring(
                Optional.ofNullable(input).map(i -> i.replaceAll("[^A-Za-z0-9]", "")).orElse(UUID.randomUUID().toString()), 0, 10);
    }

    /**
     * Sets easy git service.
     *
     * @param easyGitService the easy git service
     */
    public void setEasyGitService(EasyGitService easyGitService) {
        this.easyGitService = easyGitService;
    }
}
