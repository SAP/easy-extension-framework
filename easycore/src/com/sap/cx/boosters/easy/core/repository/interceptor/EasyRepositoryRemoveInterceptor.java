/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.interceptor;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyRepositoryCannotRemoveDirectoryInterceptorException;
import com.sap.cx.boosters.easy.core.exception.EasyRepositoryWhenInstalledExtensionsInterceptorException;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.RemoveInterceptor;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

/**
 * The interceptor to:
 * <ul>
 *     <li>allow repository deletion only if there are no installed extensions from this repository.</li>
 *     <li>cleanup the repository from the file system on repository item deletion</li>
 * </ul>
 */
public class EasyRepositoryRemoveInterceptor implements RemoveInterceptor<EasyRepositoryModel> {

    private EasyConfigurationHelper easyConfigurationHelper;

    @Override
    public void onRemove(EasyRepositoryModel repository, InterceptorContext interceptorContext) throws InterceptorException {
        Set<EasyExtensionModel> extensions = repository.getExtensions();
        if (CollectionUtils.isNotEmpty(extensions) && extensions.stream().anyMatch(EasyExtensionModel::getInstalled)) {
            throw new EasyRepositoryWhenInstalledExtensionsInterceptorException("Installed extensions exist for this repository");
        }
        processPreRemoveTasks(repository);
    }

    /**
     * removes the repository directory from the file system on repository item deletion
     *
     * @param repository the repository item
     * @throws InterceptorException if deletion fails
     */
    private void processPreRemoveTasks(EasyRepositoryModel repository) throws InterceptorException {
        if (!(repository instanceof EasyLocalRepositoryModel)) {
            try {
                FileSystemUtils.deleteRecursively(Path.of(easyConfigurationHelper.getRepositoryBaseDirectory(),
                        repository.getLocation()));
                FileSystemUtils.deleteRecursively(Path.of(easyConfigurationHelper.getInstalledBaseEasyDirectory().getAbsolutePath(),
                        EasyCoreConstants.EASY_EXTENSIONS_DIR, repository.getLocation()));
            } catch (IOException e) {
                throw new EasyRepositoryCannotRemoveDirectoryInterceptorException("Unable to delete from file system");
            }
        }
    }

    /**
     * Sets easy core helper.
     *
     * @param easyConfigurationHelper the easy core helper
     */
    public void setEasyConfigurationHelper(EasyConfigurationHelper easyConfigurationHelper) {
        this.easyConfigurationHelper = easyConfigurationHelper;
    }
}
