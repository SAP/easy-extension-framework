package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.servicelayer.user.UserService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.io.File;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyReloadExtensionsListenerTest {

    @InjectMocks
    private EasyReloadExtensionsListener listener;

    @Mock
    private EasyConfigurationHelper easyConfigurationHelper;

    @Mock
    private EasyEventService easyEventService;

    @Mock
    private EasyEventProcessor easyEventProcessor;

    @Mock
    private CloudStorageSynchronizer easyCloudStorageSynchronizer;

    @Mock
    private EasyExtensionService easyExtensionService;

    @Mock
    private UserService userService;

    @Before
    public void setUp() throws Exception {
        listener = new EasyReloadExtensionsListener();
        openMocks(this).close();

        EmployeeModel user = mock(EmployeeModel.class);
        doReturn(user).when(userService).getAdminUser();
        doNothing().when(userService).setCurrentUser(user);

    }

    @Test
    public void onEventValidateSetCurrentUser() {
        EasyStartupEvent event = mock(EasyStartupEvent.class);
        listener.onEvent(event);
        verify(userService, atLeastOnce()).getAdminUser();
        verify(userService, atLeastOnce()).setCurrentUser(any());
    }

    @Test
    public void onEventLocalMediaStorage() {
        doReturn(false).when(easyConfigurationHelper).isAzureBlobMediaStorageStrategyUsed();
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(List.of(extension)).when(easyExtensionService).getInstalledExtensions();
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(List.of(event)).when(easyEventService).createStartupEvents(anyList());
        doNothing().when(easyEventProcessor).processSynchronously(event);
        EasyStartupEvent startupEvent = mock(EasyStartupEvent.class);
        listener.onEvent(startupEvent);
        verify(easyEventProcessor, atMostOnce()).processSynchronously(event);
    }

    @Test
    public void onEventCloudMediaStorage() {
        doReturn(true).when(easyConfigurationHelper).isAzureBlobMediaStorageStrategyUsed();
        File directory = mock(File.class);
        doReturn(directory).when(easyConfigurationHelper).getInstalledBaseEasyDirectory();
        doNothing().when(easyCloudStorageSynchronizer).synchronizeFromBlobStorage(directory);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(List.of(extension)).when(easyExtensionService).getInstalledExtensions();
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(List.of(event)).when(easyEventService).createStartupEvents(anyList());
        doNothing().when(easyEventProcessor).processSynchronously(event);
        EasyStartupEvent startupEvent = mock(EasyStartupEvent.class);
        listener.onEvent(startupEvent);
        verify(easyEventProcessor, atMostOnce()).processSynchronously(event);
    }
}
