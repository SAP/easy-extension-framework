package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.startup.EasyStartupLoadingStatusHolder;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.OngoingStubbing;

import java.io.File;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.*;

@UnitTest
@ExtendWith(MockitoExtension.class)
class EasyReloadExtensionsListenerTest {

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

    @Mock
    private EasyStartupLoadingStatusHolder easyStartupLoadingStatusHolder;

    @Mock
    private EasyCoreHelper easyCoreHelper;

    @Mock
    private ModelService modelService;

    @TempDir
    private File directory;

    @BeforeEach
    void setUp() {
        EmployeeModel user = mock(EmployeeModel.class);
        doReturn(user).when(userService).getAdminUser();
        doNothing().when(userService).setCurrentUser(user);
    }

    // -----------------------------------------------------------------------
    // onEvent – local storage vs. cloud storage strategy
    // -----------------------------------------------------------------------

    static Stream<Arguments> storageStrategyCases() {
        return Stream.of(
                arguments("local media storage",  false),
                arguments("cloud media storage",  true)
        );
    }

    @ParameterizedTest(name = "onEvent [{0}] sets current user and processes startup events")
    @MethodSource("storageStrategyCases")
    void onEvent_setsAdminUserAndProcessesStartupEvents(String description, boolean azureBlobStorageUsed) {
        // common stubs
        doReturn(azureBlobStorageUsed).when(easyConfigurationHelper).isAzureBlobMediaStorageStrategyUsed();

        if (azureBlobStorageUsed) {
            File directory = mock(File.class);
            doReturn(directory).when(easyConfigurationHelper).getInstalledBaseEasyDirectory();
            doNothing().when(easyCloudStorageSynchronizer).synchronizeFromBlobStorage(directory);
        }

        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(List.of(extension)).when(easyExtensionService).getInstalledExtensions();
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(List.of(event)).when(easyEventService).createStartupEvents(anyList());
        doNothing().when(easyEventProcessor).processSynchronously(event);

        listener.onEvent(mock(EasyStartupEvent.class));

        // always: admin user must be set as current user
        verify(userService, atLeastOnce()).getAdminUser();
        verify(userService, atLeastOnce()).setCurrentUser(any());

        // always: startup events must be processed
        verify(easyEventProcessor, atMostOnce()).processSynchronously(event);

        // cloud-only: blob sync must be invoked
        if (azureBlobStorageUsed) {
            verify(easyCloudStorageSynchronizer, atMostOnce())
                    .synchronizeFromBlobStorage(any(File.class));
        } else {
            verify(easyCloudStorageSynchronizer, never())
                    .synchronizeFromBlobStorage(any());
        }

        verify(easyStartupLoadingStatusHolder).setEasyStartupLoadFinished();
    }

    // -----------------------------------------------------------------------
    // onEvent – what is loaded, and what is tried again
    // -----------------------------------------------------------------------

    @ParameterizedTest(name = "a reload with status {0} counts as loaded: {1}")
    @CsvSource({"SUCCESS,true", "WARNING,true", "FAILED,false", "RUNNING,false"})
    void onEvent_status(final String status, final boolean loaded) {
        final EasyExtensionModel extension = this.installedExtension(status);

        listener.onEvent(mock(EasyStartupEvent.class));

        verify(easyStartupLoadingStatusHolder, times(loaded ? 1 : 0)).addLoadedExtension(extension);
    }

    @Test
    void onEvent_reloadFailsOnce_isTriedAgain() {
        this.threeAttempts();
        final EasyExtensionModel extension = this.installedExtension("FAILED", "SUCCESS");

        listener.onEvent(mock(EasyStartupEvent.class));

        verify(easyEventProcessor, times(2)).processSynchronously(any());
        verify(easyStartupLoadingStatusHolder).addLoadedExtension(extension);
    }

    @Test
    void onEvent_reloadAlwaysFails_givesUp() {
        this.threeAttempts();
        this.installedExtension("FAILED");

        listener.onEvent(mock(EasyStartupEvent.class));

        verify(easyEventProcessor, times(3)).processSynchronously(any());
        verify(easyStartupLoadingStatusHolder, never()).addLoadedExtension(any());
        verify(easyStartupLoadingStatusHolder).setEasyStartupLoadFinished();
    }

    @Test
    void onEvent_directoryMissing_isNotLoaded() {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(List.of(extension)).when(easyExtensionService).getInstalledExtensions();
        doReturn(new File(directory, "missing").getPath()).when(easyCoreHelper).getInstallationDirectory(extension);

        listener.onEvent(mock(EasyStartupEvent.class));

        verify(easyEventService).createStartupEvents(List.of());
        verify(easyStartupLoadingStatusHolder, never()).addLoadedExtension(any());
    }

    @Test
    void onEvent_synchronizationFailsOnce_isTriedAgain() {
        this.threeAttempts();
        final EasyExtensionModel extension = this.installedExtension("SUCCESS");
        doReturn(true).when(easyConfigurationHelper).isAzureBlobMediaStorageStrategyUsed();
        doThrow(new IllegalStateException("no connection")).doNothing().when(easyCloudStorageSynchronizer).synchronizeFromBlobStorage(any());

        listener.onEvent(mock(EasyStartupEvent.class));

        verify(easyCloudStorageSynchronizer, times(2)).synchronizeFromBlobStorage(any());
        verify(easyStartupLoadingStatusHolder).addLoadedExtension(extension);
    }

    @Test
    void onEvent_synchronizationAlwaysFails_loadsNothing() {
        this.threeAttempts();
        doReturn(true).when(easyConfigurationHelper).isAzureBlobMediaStorageStrategyUsed();
        doThrow(new IllegalStateException("no connection")).when(easyCloudStorageSynchronizer).synchronizeFromBlobStorage(any());

        listener.onEvent(mock(EasyStartupEvent.class));

        verify(easyCloudStorageSynchronizer, times(3)).synchronizeFromBlobStorage(any());
        verify(easyEventProcessor, never()).processSynchronously(any());
        verify(easyStartupLoadingStatusHolder).setEasyStartupLoadFinished();
    }

    private void threeAttempts() {
        listener.setLoadAttempts(3);
        listener.setRetryPauseMillis(1);
    }

    /**
     * An installed extension whose reloads end with these states, one after the other.
     */
    private EasyExtensionModel installedExtension(final String... states) {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(List.of(extension)).when(easyExtensionService).getInstalledExtensions();
        doReturn(directory.getPath()).when(easyCoreHelper).getInstallationDirectory(extension);
        final EasyEventModel event = mock(EasyEventModel.class);
        doReturn(extension).when(event).getExtension();
        OngoingStubbing<EasyEventStatusType> status = when(event.getStatus());
        for (final String state : states) {
            status = status.thenReturn(EasyEventStatusType.valueOf(state));
        }
        doReturn(List.of(event)).when(easyEventService).createStartupEvents(List.of(extension));
        return extension;
    }

    @Test
    void onEvent_failure_doesNotKeepTheServerWaiting() {
        doThrow(new IllegalStateException("no database")).when(easyExtensionService).getInstalledExtensions();

        assertThrows(IllegalStateException.class, () -> listener.onEvent(mock(EasyStartupEvent.class)));

        verify(easyStartupLoadingStatusHolder).setEasyStartupLoadFinished();
    }
}
