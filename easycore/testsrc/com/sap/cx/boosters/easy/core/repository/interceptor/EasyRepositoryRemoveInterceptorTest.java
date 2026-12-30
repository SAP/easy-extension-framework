/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.repository.interceptor;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyRepositoryWhenInstalledExtensionsInterceptorException;
import com.sap.cx.boosters.easy.core.exception.EasySystemItemLockedInterceptorException;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import org.apache.commons.configuration2.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@UnitTest
class EasyRepositoryRemoveInterceptorTest {

    @TempDir
    Path tempDir;

    @InjectMocks
    private EasyRepositoryRemoveInterceptor interceptor;

    @Mock
    private EasyConfigurationHelper easyConfigurationHelper;

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private Configuration configuration;

    @Mock
    private InterceptorContext interceptorContext;

    @BeforeEach
    void setUp() throws Exception {
        interceptor = new EasyRepositoryRemoveInterceptor();
        MockitoAnnotations.openMocks(this).close();
        when(easyConfigurationHelper.getRepositoryBaseDirectory()).thenReturn(tempDir.toString());
        when(easyConfigurationHelper.getInstalledBaseEasyDirectory())
                .thenReturn(tempDir.toFile());
    }

    @Test
    void onRemove_repositoryHasInstalledExtension_throwsWhenInstalledExtensionsException() {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        EasyExtensionModel ext = mock(EasyExtensionModel.class);
        when(ext.getInstalled()).thenReturn(true);
        when(repo.getExtensions()).thenReturn(Set.of(ext));

        assertThrows(EasyRepositoryWhenInstalledExtensionsInterceptorException.class,
                () -> interceptor.onRemove(repo, interceptorContext));
    }

    @Test
    void onRemove_extensionsNotInstalled_proceedsWithDeletion() {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        EasyExtensionModel ext = mock(EasyExtensionModel.class);
        when(ext.getInstalled()).thenReturn(false);
        when(repo.getExtensions()).thenReturn(Set.of(ext));
        when(repo.getLocation()).thenReturn("/test-repo");

        assertDoesNotThrow(() -> interceptor.onRemove(repo, interceptorContext));
    }

    @Test
    void onRemove_noExtensions_proceedsWithDeletion() {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        when(repo.getExtensions()).thenReturn(Set.of());
        when(repo.getLocation()).thenReturn("/empty-repo");

        assertDoesNotThrow(() -> interceptor.onRemove(repo, interceptorContext));
    }

    @Test
    void onRemove_localRepository_skipsFileDeletion() throws InterceptorException {
        EasyLocalRepositoryModel localRepo = mock(EasyLocalRepositoryModel.class);
        when(localRepo.getExtensions()).thenReturn(Set.of());
        when(localRepo.getLocation()).thenReturn("/local/path");

        interceptor.onRemove(localRepo, interceptorContext);

        verify(easyConfigurationHelper, never()).getRepositoryBaseDirectory();
    }

    @Test
    void onRemove_multipleExtensionsNoneInstalled_proceedsWithDeletion() {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        EasyExtensionModel ext1 = mock(EasyExtensionModel.class);
        EasyExtensionModel ext2 = mock(EasyExtensionModel.class);
        when(ext1.getInstalled()).thenReturn(false);
        when(ext2.getInstalled()).thenReturn(false);
        when(repo.getExtensions()).thenReturn(Set.of(ext1, ext2));
        when(repo.getLocation()).thenReturn("/repo");

        assertDoesNotThrow(() -> interceptor.onRemove(repo, interceptorContext));
    }

    @Test
    void onRemove_systemRepository_lockingEnabled_throwsSystemItemLocked() {
        EasySystemGitRepositoryModel repo = mock(EasySystemGitRepositoryModel.class);
        when(repo.getCode()).thenReturn("sys-repo");
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(configuration.getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true)).thenReturn(true);

        assertThrows(EasySystemItemLockedInterceptorException.class,
                () -> interceptor.onRemove(repo, interceptorContext));
    }

    @Test
    void onRemove_systemRepository_lockingDisabled_proceedsWithDeletion() {
        EasySystemGitRepositoryModel repo = mock(EasySystemGitRepositoryModel.class);
        when(repo.getExtensions()).thenReturn(Set.of());
        when(repo.getLocation()).thenReturn("/sys-repo");
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(configuration.getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true)).thenReturn(false);

        assertDoesNotThrow(() -> interceptor.onRemove(repo, interceptorContext));
    }

    @Test
    void onRemove_locationOutsideOfTheRepositories_keepsTheFiles() throws Exception {
        final Path other = Files.createDirectory(tempDir.resolve("other"));
        final Path repositories = Files.createDirectory(tempDir.resolve("repositories"));
        when(easyConfigurationHelper.getRepositoryBaseDirectory()).thenReturn(repositories.toString());
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        when(repo.getExtensions()).thenReturn(Set.of());
        when(repo.getLocation()).thenReturn("/../other");

        interceptor.onRemove(repo, interceptorContext);

        assertTrue(Files.exists(other));
    }
}
