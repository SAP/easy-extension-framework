/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.interceptor;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyRepositoryCannotRemoveDirectoryInterceptorException;
import com.sap.cx.boosters.easy.core.exception.EasyRepositoryWhenInstalledExtensionsInterceptorException;
import com.sap.cx.boosters.easy.core.exception.EasySystemItemLockedInterceptorException;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.RepositoryLocation;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.RemoveInterceptor;
import org.apache.commons.collections4.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger LOG = LoggerFactory.getLogger(EasyRepositoryRemoveInterceptor.class);

    private EasyConfigurationHelper easyConfigurationHelper;

    private ConfigurationService configurationService;

    @Override
    public void onRemove(final EasyRepositoryModel repository, final InterceptorContext interceptorContext) throws InterceptorException {
        if (repository instanceof EasySystemGitRepositoryModel && isSystemLockingEnabled()) {
            throw new EasySystemItemLockedInterceptorException(String.format(
                    "System repository '%s' cannot be removed while system item locking is enabled.", repository.getCode()));
        }
        final Set<EasyExtensionModel> extensions = repository.getExtensions();
        if (CollectionUtils.isNotEmpty(extensions) && extensions.stream().anyMatch(EasyExtensionModel::getInstalled)) {
            throw new EasyRepositoryWhenInstalledExtensionsInterceptorException("Installed extensions exist for this repository");
        }
        processPreRemoveTasks(repository);
    }

    private boolean isSystemLockingEnabled() {
        return configurationService.getConfiguration().getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true);
    }

    /**
     * removes the repository directory from the file system on repository item deletion
     *
     * @param repository the repository item
     * @throws InterceptorException if deletion fails
     */
    private void processPreRemoveTasks(final EasyRepositoryModel repository) throws InterceptorException {
        if (!(repository instanceof EasyLocalRepositoryModel)) {
            try {
                FileSystemUtils.deleteRecursively(RepositoryLocation.resolve(
                        Path.of(easyConfigurationHelper.getRepositoryBaseDirectory()), repository.getLocation()));
                FileSystemUtils.deleteRecursively(RepositoryLocation.resolve(
                        Path.of(easyConfigurationHelper.getInstalledBaseEasyDirectory().getAbsolutePath(), EasyCoreConstants.EASY_EXTENSIONS_DIR),
                        repository.getLocation()));
            } catch (final IllegalArgumentException exception) {
                // An item from before this check. It can be removed, but no other directory with it.
                LOG.warn("Kept the files of repository '{}': {}", repository.getCode(), exception.getMessage());
            } catch (final IOException exception) {
                throw new EasyRepositoryCannotRemoveDirectoryInterceptorException("Unable to delete from file system");
            }
        }
    }

    /**
     * Sets easy core helper.
     *
     * @param easyConfigurationHelper the easy core helper
     */
    public void setEasyConfigurationHelper(final EasyConfigurationHelper easyConfigurationHelper) {
        this.easyConfigurationHelper = easyConfigurationHelper;
    }

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}
