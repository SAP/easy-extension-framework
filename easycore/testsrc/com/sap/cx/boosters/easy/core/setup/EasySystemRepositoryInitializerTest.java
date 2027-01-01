package com.sap.cx.boosters.easy.core.setup;

import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
class EasySystemRepositoryInitializerTest {

    @Test
    @SuppressWarnings("unchecked")
    void failedUpdateIsMarkedAndDoesNotStopTheOtherRepositories() throws EasyCoreException {
        final EasyInstaller installer = mock(EasyInstaller.class);
        final GenericDao<EasySystemGitRepositoryModel> repositories = mock(GenericDao.class);
        final EasyExtensionDao extensions = mock(EasyExtensionDao.class);
        final EasyEventService events = mock(EasyEventService.class);
        final EasyEventModel failed = mock(EasyEventModel.class);
        final EasyEventModel updated = mock(EasyEventModel.class);
        final EasySystemRepositoryInitializer initializer = new EasySystemRepositoryInitializer();
        initializer.setEasyInstaller(installer);
        initializer.setSystemRepositoryGenericDao(repositories);
        initializer.setEasyExtensionGenericDao(extensions);
        initializer.setEasyEventService(events);
        initializer.setModelService(mock(ModelService.class));
        final List<EasySystemGitRepositoryModel> found = List.of(repository("one"), repository("two"));
        when(repositories.find(any(Map.class))).thenReturn(found);
        when(extensions.find(any(Map.class))).thenReturn(List.of());
        when(installer.updateRepository("one", false)).thenThrow(new EasyCoreException("not reachable", "EVT-1", null));
        when(installer.updateRepository("two", false)).thenReturn("EVT-2");
        when(events.getEventForCode("EVT-1")).thenReturn(failed);
        when(events.getEventForCode("EVT-2")).thenReturn(updated);

        initializer.initializeSystemRepositories();

        verify(failed).setInit(Boolean.TRUE);
        verify(updated).setInit(Boolean.TRUE);
    }

    private static EasySystemGitRepositoryModel repository(final String code) {
        final EasySystemGitRepositoryModel repository = mock(EasySystemGitRepositoryModel.class);
        when(repository.getCode()).thenReturn(code);
        return repository;
    }
}
