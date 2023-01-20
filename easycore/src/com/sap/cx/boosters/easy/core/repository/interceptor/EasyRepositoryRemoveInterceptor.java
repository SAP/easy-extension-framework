/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.interceptor;

import com.sap.cx.boosters.easy.core.exception.EasyRepositoryCannotRemoveDirectoryInterceptorException;
import com.sap.cx.boosters.easy.core.exception.EasyRepositoryWhenInstalledExtensionsInterceptorException;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.RemoveInterceptor;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

/**
 * The type Easy repository remove interceptor.
 */
public class EasyRepositoryRemoveInterceptor implements RemoveInterceptor<EasyRepositoryModel> {

    private EasyCoreHelper easyCoreHelper;

    @Override
    public void onRemove(EasyRepositoryModel repository, InterceptorContext interceptorContext) throws InterceptorException {
        Set<EasyExtensionModel> extensions = repository.getExtensions();
        if (CollectionUtils.isNotEmpty(extensions)) {
            if(extensions.stream().anyMatch(EasyExtensionModel::getInstalled)){
                throw new EasyRepositoryWhenInstalledExtensionsInterceptorException("Installed extensions exist for this repository");
            }
        }
        processPreRemoveTasks(repository);
    }

    private void processPreRemoveTasks(EasyRepositoryModel repository) throws InterceptorException {
        try {
            FileSystemUtils.deleteRecursively(Path.of(easyCoreHelper.getRepositoryBaseDirectory(),
                    repository.getLocation()));
        } catch (IOException e) {
            throw new EasyRepositoryCannotRemoveDirectoryInterceptorException("Unable to delete from file system");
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
