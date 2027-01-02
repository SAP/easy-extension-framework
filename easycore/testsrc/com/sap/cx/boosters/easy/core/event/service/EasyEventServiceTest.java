package com.sap.cx.boosters.easy.core.event.service;

import com.sap.cx.boosters.easy.core.configuration.service.EasyConfigurationSchemaService;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.configurer.EasyEventConfigurer;
import com.sap.cx.boosters.easy.core.event.service.impl.DefaultEasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.locking.ItemLockedForProcessingException;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultEasyEventService Tests")
class EasyEventServiceTest {

    @InjectMocks
    private DefaultEasyEventService easyEventService;

    @Mock
    private ModelService modelService;

    @Mock
    private EasyEventConfigurer easyEventConfigurer;

    @Mock
    private EasyConfigurationSchemaService easyConfigurationSchemaService;

    // =========================================================================
    // getLatestEventForExtension
    // =========================================================================

    @Test
    @DisplayName("getLatestEventForExtension(null) throws IllegalArgumentException")
    void getLatestEventForExtensionNullExtension() {
        assertThrows(IllegalArgumentException.class, () -> easyEventService.getLatestEventForExtension(null));
    }

    @Test
    @DisplayName("getLatestEventForExtension returns the most recent event by start date")
    void getLatestEventForExtension() {
        final Calendar calendar = Calendar.getInstance();
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);

        final EasyEventModel event1 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 1);
        doReturn(calendar.getTime()).when(event1).getStart();

        final EasyEventModel event2 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 2);
        doReturn(calendar.getTime()).when(event2).getStart();

        final EasyEventModel event3 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 3);
        doReturn(calendar.getTime()).when(event3).getStart();

        doReturn(List.of(event1, event2, event3)).when(extension).getEvents();

        assertEquals(event3, easyEventService.getLatestEventForExtension(extension));
    }

    @Test
    @DisplayName("getLatestEventForExtension returns null when extension has no events")
    void getLatestEventForExtensionNoEvent() {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(Collections.emptyList()).when(extension).getEvents();

        assertNull(easyEventService.getLatestEventForExtension(extension));
    }

    // =========================================================================
    // getLatestEventForRepository
    // =========================================================================

    @Test
    @DisplayName("getLatestEventForRepository(null) throws IllegalArgumentException")
    void getLatestEventForRepositoryNullRepository() {
        assertThrows(IllegalArgumentException.class, () -> easyEventService.getLatestEventForRepository(null));
    }

    @Test
    @DisplayName("getLatestEventForRepository returns the most recent repository-level event by start date")
    void getLatestEventForRepository() {
        final Calendar calendar = Calendar.getInstance();
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);

        final EasyEventModel event1 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 1);
        doReturn(calendar.getTime()).when(event1).getStart();

        final EasyEventModel event2 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 2);
        doReturn(calendar.getTime()).when(event2).getStart();

        final EasyEventModel event3 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 3);
        doReturn(calendar.getTime()).when(event3).getStart();

        doReturn(List.of(event1, event2, event3)).when(repository).getEvents();

        assertEquals(event3, easyEventService.getLatestEventForRepository(repository));
    }

    @Test
    @DisplayName("getLatestEventForRepository skips extension-level events and returns latest repository-only event")
    void getLatestEventForRepositoryExtensionEventsExist() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);

        // event1 (Oct 1) — extension event → must be skipped (getStart() never called)
        final EasyEventModel event1 = mock(EasyEventModel.class);
        doReturn(extension).when(event1).getExtension();

        // event2 — repository event → expected latest repository event (sole repo event, getStart() never called)
        final EasyEventModel event2 = mock(EasyEventModel.class);

        // event3 (Oct 3) — extension event → must be skipped (getStart() never called)
        final EasyEventModel event3 = mock(EasyEventModel.class);
        doReturn(extension).when(event3).getExtension();

        doReturn(List.of(event1, event2, event3)).when(repository).getEvents();

        assertEquals(event2, easyEventService.getLatestEventForRepository(repository));
    }

    @Test
    @DisplayName("getLatestEventForRepository returns null when repository has no events")
    void getLatestEventForRepositoryNoEvent() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(Collections.emptyList()).when(repository).getEvents();

        assertNull(easyEventService.getLatestEventForRepository(repository));
    }

    @Test
    @DisplayName("getLatestEventForRepository returns null when all events are extension-level")
    void getLatestEventForRepositoryAllEventsAreExtensionLevel() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);

        final EasyEventModel event1 = mock(EasyEventModel.class);
        doReturn(extension).when(event1).getExtension();
        final EasyEventModel event2 = mock(EasyEventModel.class);
        doReturn(extension).when(event2).getExtension();

        doReturn(List.of(event1, event2)).when(repository).getEvents();

        assertNull(easyEventService.getLatestEventForRepository(repository));
    }

    // =========================================================================
    // createEvent(EasyRepositoryModel, EasyEventTypeEnum) — guard checks
    // =========================================================================

    @Test
    @DisplayName("createEvent(null repository, UPDATE_REPOSITORY) throws IllegalArgumentException")
    void createEventRepositoryNullRepository() {
        assertThrows(IllegalArgumentException.class,
                () -> easyEventService.createEvent((EasyRepositoryModel) null, EasyEventTypeEnum.UPDATE_REPOSITORY));
    }

    @Test
    @DisplayName("createEvent(repository, null type) throws IllegalArgumentException")
    void createEventRepositoryNullType() {
        assertThrows(IllegalArgumentException.class,
                () -> easyEventService.createEvent(mock(EasyRepositoryModel.class), null));
    }

    // =========================================================================
    // createEvent(EasyExtensionModel, EasyEventTypeEnum) — guard checks
    // — parameterized: null extension for all extension event types
    // =========================================================================

    @ParameterizedTest(name = "createEvent(null extension, {0}) throws IllegalArgumentException")
    @EnumSource(value = EasyEventTypeEnum.class, names = {"INSTALL_EXTENSION", "REINSTALL_EXTENSION", "UNINSTALL_EXTENSION"})
    @DisplayName("createEvent(null extension, <extension type>) throws IllegalArgumentException")
    void createEventNullExtension(final EasyEventTypeEnum eventType) {
        assertThrows(IllegalArgumentException.class,
                () -> easyEventService.createEvent((EasyExtensionModel) null, eventType));
    }

    @Test
    @DisplayName("createEvent(extension, null type) throws IllegalArgumentException")
    void createEventExtensionNullType() {
        assertThrows(IllegalArgumentException.class,
                () -> easyEventService.createEvent(mock(EasyExtensionModel.class), null));
    }

    // =========================================================================
    // createEvent — running event guard (ItemLockedForProcessingException)
    // =========================================================================

    @Test
    @DisplayName("createEvent(repository, UPDATE_REPOSITORY) throws ItemLockedForProcessingException when repository event is RUNNING")
    void createEventRepositoryRunningEventExists() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);

        final EasyEventModel existingEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.RUNNING).when(existingEvent).getStatus();
        doReturn(List.of(existingEvent)).when(repository).getEvents();

        assertThrows(ItemLockedForProcessingException.class,
                () -> easyEventService.createEvent(repository, EasyEventTypeEnum.UPDATE_REPOSITORY));
    }

    @ParameterizedTest(name = "createEvent(extension, {0}) throws ItemLockedForProcessingException when extension event is RUNNING")
    @EnumSource(value = EasyEventTypeEnum.class, names = {"INSTALL_EXTENSION", "REINSTALL_EXTENSION", "UNINSTALL_EXTENSION"})
    @DisplayName("createEvent(extension, <type>) throws ItemLockedForProcessingException when extension event is RUNNING")
    void createEventExtensionRunningEventExists(final EasyEventTypeEnum eventType) {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        lenient().doReturn(true).when(extension).getInstalled();
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(extension).getRepository();

        // Repository event is not running → pass the repository guard
        final EasyEventModel existingRepositoryEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingRepositoryEvent).getStatus();
        doReturn(List.of(existingRepositoryEvent)).when(repository).getEvents();

        // Extension event IS running → should throw
        final EasyEventModel existingExtensionEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.RUNNING).when(existingExtensionEvent).getStatus();
        doReturn(List.of(existingExtensionEvent)).when(extension).getEvents();

        assertThrows(ItemLockedForProcessingException.class,
                () -> easyEventService.createEvent(extension, eventType));
    }

    // =========================================================================
    // createEvent — happy path
    // =========================================================================

    @Test
    @DisplayName("createEvent(repository, UPDATE_REPOSITORY) creates, configures and saves a new event")
    void createEventUpdateRepository() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);

        final EasyEventModel existingEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingEvent).getStatus();
        doReturn(List.of(existingEvent)).when(repository).getEvents();

        final EasyEventModel newEvent = mock(EasyEventModel.class);
        doReturn(newEvent).when(modelService).create(EasyEventModel.class);

        assertNotNull(easyEventService.createEvent(repository, EasyEventTypeEnum.UPDATE_REPOSITORY));
        verify(newEvent, times(1)).setRepository(repository);
        verify(newEvent, times(1)).setType(EasyEventTypeEnum.UPDATE_REPOSITORY);
        verify(easyEventConfigurer, times(1)).configure(newEvent);
        verify(modelService, times(1)).save(newEvent);
    }

    @ParameterizedTest(name = "createEvent(extension, {0}) creates, configures and saves a new event")
    @EnumSource(value = EasyEventTypeEnum.class, names = {"INSTALL_EXTENSION", "REINSTALL_EXTENSION", "UNINSTALL_EXTENSION"})
    @DisplayName("createEvent(extension, <type>) creates, configures, and saves a new event for all extension event types")
    void createEventForExtension(final EasyEventTypeEnum eventType) {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        lenient().doReturn(true).when(extension).getInstalled();
        doReturn(repository).when(extension).getRepository();

        // Neither repository nor extension has running events
        final EasyEventModel existingRepositoryEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingRepositoryEvent).getStatus();

        final EasyEventModel existingExtensionEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingExtensionEvent).getStatus();
        doReturn(extension).when(existingExtensionEvent).getExtension(); // marks it as extension-level → filtered out by getLatestEventForRepository
        doReturn(List.of(existingExtensionEvent)).when(extension).getEvents();

        doReturn(List.of(existingRepositoryEvent, existingExtensionEvent)).when(repository).getEvents();

        final EasyEventModel newEvent = mock(EasyEventModel.class);
        doReturn(newEvent).when(modelService).create(EasyEventModel.class);

        assertNotNull(easyEventService.createEvent(extension, eventType));
        verify(newEvent, times(1)).setRepository(repository);
        verify(newEvent, times(1)).setExtension(extension);
        verify(newEvent, times(1)).setType(eventType);
        verify(easyEventConfigurer, times(1)).configure(newEvent);
        verify(modelService, times(1)).save(newEvent);
    }

    @Test
    @DisplayName("createEvent refuses to uninstall an extension that is not installed")
    void createUninstallEventNotInstalled() {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(false).when(extension).getInstalled();

        assertThrows(IllegalArgumentException.class,
                () -> easyEventService.createEvent(extension, EasyEventTypeEnum.UNINSTALL_EXTENSION));
        verify(modelService, never()).create(EasyEventModel.class);
    }

    // =========================================================================
    // createEvent — check of the install configuration
    // =========================================================================

    private EasyExtensionModel extensionWithSite(final String site) throws Exception {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn("{\"properties\":{\"site\":{\"enum\":[\"${websiteUids}\"]}}}").when(extension).getConfigurationSchema();
        doReturn("{\"site\":\"" + site + "\"}").when(extension).getConfiguration();
        doReturn(Map.of("properties", Map.of("site", Map.of("enum", List.of("electronics", "apparel")))))
                .when(easyConfigurationSchemaService).getResolvedSchema(extension);
        return extension;
    }

    @Test
    @DisplayName("createEvent accepts a value that the wizard offered from a provider")
    void createInstallEventAcceptsProviderValue() throws Exception {
        final EasyExtensionModel extension = extensionWithSite("electronics");
        doReturn(mock(EasyRepositoryModel.class)).when(extension).getRepository();
        doReturn(mock(EasyEventModel.class)).when(modelService).create(EasyEventModel.class);

        assertNotNull(easyEventService.createEvent(extension, EasyEventTypeEnum.INSTALL_EXTENSION));
    }

    @Test
    @DisplayName("createEvent refuses another value and says why")
    void createInstallEventRefusesOtherValue() throws Exception {
        final EasyExtensionModel extension = extensionWithSite("other");

        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> easyEventService.createEvent(extension, EasyEventTypeEnum.INSTALL_EXTENSION));

        assertTrue(exception.getMessage().contains("site"), exception.getMessage());
        assertTrue(exception.getMessage().contains("electronics"), exception.getMessage());
        verify(modelService, never()).create(EasyEventModel.class);
    }

    // =========================================================================
    // createStartupEvents
    // =========================================================================

    @Test
    @DisplayName("createStartupEvents creates one event per extension and returns all")
    void createStartupEvents() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);

        final EasyExtensionModel extension1 = mock(EasyExtensionModel.class);
        doReturn(repository).when(extension1).getRepository();
        final EasyExtensionModel extension2 = mock(EasyExtensionModel.class);
        doReturn(repository).when(extension2).getRepository();

        final EasyEventModel newEvent1 = mock(EasyEventModel.class);
        final EasyEventModel newEvent2 = mock(EasyEventModel.class);
        doReturn(newEvent1).doReturn(newEvent2).when(modelService).create(EasyEventModel.class);

        final List<EasyEventModel> result = easyEventService.createStartupEvents(List.of(extension1, extension2));

        assertEquals(2, result.size());
        verify(modelService, times(2)).create(EasyEventModel.class);
        verify(easyEventConfigurer, times(2)).configure(any());
        verify(modelService, times(2)).save(any());
    }

    @Test
    @DisplayName("createStartupEvents returns empty list for empty input")
    void createStartupEventsEmptyList() {
        final List<EasyEventModel> result = easyEventService.createStartupEvents(Collections.emptyList());
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // =========================================================================
    // getCompletionProgress
    // =========================================================================

    @Test
    @DisplayName("getCompletionProgress stays below 100 if more nodes take part than were known at creation")
    void getCompletionProgressMoreNodesThanKnown() {
        final EasyLocalEventModel done = mock(EasyLocalEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(done).getStatus();
        final EasyLocalEventModel running = mock(EasyLocalEventModel.class);
        doReturn(EasyEventStatusType.RUNNING).when(running).getStatus();

        final EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.RUNNING).when(event).getStatus();
        doReturn(List.of(done, running)).when(event).getLocalEvents();
        doReturn(1).when(event).getClusterSizeOnEventCreation();

        assertEquals(50, easyEventService.getCompletionProgress(event));
    }

    @Test
    @DisplayName("getCompletionProgress of a repository update counts all nodes")
    void getCompletionProgressOfRepositoryUpdate() {
        final EasyLocalEventModel done = mock(EasyLocalEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(done).getStatus();

        final EasyEventModel event = mock(EasyEventModel.class);
        lenient().doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(event).getType();
        doReturn(EasyEventStatusType.RUNNING).when(event).getStatus();
        doReturn(List.of(done)).when(event).getLocalEvents();
        doReturn(2).when(event).getClusterSizeOnEventCreation();

        assertEquals(50, easyEventService.getCompletionProgress(event));
    }

    // =========================================================================
    // Actions for all extensions of a repository
    // =========================================================================

    private static EasyEventModel event(final EasyEventStatusType status) {
        final EasyEventModel event = mock(EasyEventModel.class);
        lenient().doReturn(status).when(event).getStatus();
        return event;
    }

    @Test
    @DisplayName("createRepositoryOperationEvent keeps the extensions in their order and runs on one node")
    void createRepositoryOperationEvent() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        final EasyEventModel newEvent = mock(EasyEventModel.class);
        doReturn(newEvent).when(modelService).create(EasyEventModel.class);

        assertEquals(newEvent, easyEventService.createRepositoryOperationEvent(repository, EasyEventTypeEnum.INSTALL_REPOSITORY, List.of("b", "a")));

        verify(newEvent).setPlannedExtensions(List.of("b", "a"));
        verify(newEvent).setClusterSizeOnEventCreation(1);
        verify(newEvent, never()).setExtension(any());
        verify(modelService).save(newEvent);
    }

    @Test
    @DisplayName("createRepositoryOperationEvent refuses event types for one extension")
    void createRepositoryOperationEventOtherType() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        assertThrows(IllegalArgumentException.class,
                () -> easyEventService.createRepositoryOperationEvent(repository, EasyEventTypeEnum.INSTALL_EXTENSION, List.of()));
    }

    @Test
    @DisplayName("createRepositoryOperationEvent waits for no running event of an extension, it refuses")
    void createRepositoryOperationEventExtensionIsRunning() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        final EasyEventModel running = event(EasyEventStatusType.RUNNING);
        doReturn(Set.of(extension)).when(repository).getExtensions();
        doReturn(List.of(running)).when(extension).getEvents();

        assertThrows(ItemLockedForProcessingException.class,
                () -> easyEventService.createRepositoryOperationEvent(repository, EasyEventTypeEnum.REINSTALL_REPOSITORY, List.of("a")));
        verify(modelService, never()).create(EasyEventModel.class);
    }

    @Test
    @DisplayName("Only the events of the running action itself are created, and they have its user")
    void createEventWithinRepositoryOperation() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(repository).when(extension).getRepository();
        final UserModel user = mock(UserModel.class);
        final EasyEventModel repositoryEvent = event(EasyEventStatusType.RUNNING);
        doReturn(user).when(repositoryEvent).getUser();
        doReturn(List.of(repositoryEvent)).when(repository).getEvents();
        final EasyEventModel newEvent = mock(EasyEventModel.class);
        doReturn(newEvent).when(modelService).create(EasyEventModel.class);

        assertThrows(ItemLockedForProcessingException.class, () -> easyEventService.createEvent(extension, EasyEventTypeEnum.REINSTALL_EXTENSION));
        assertEquals(newEvent, easyEventService.createEvent(extension, EasyEventTypeEnum.REINSTALL_EXTENSION, repositoryEvent));

        verify(newEvent).setRepositoryEvent(repositoryEvent);
        verify(newEvent).setUser(user);
    }

    @ParameterizedTest(name = "{0} of 3 extensions done: {1} %")
    @CsvSource({"0, 0", "1, 33", "3, 99"})
    @DisplayName("getCompletionProgress of an action for all extensions counts the extensions")
    void getCompletionProgressOfRepositoryOperation(final int done, final int expected) {
        final EasyEventModel event = event(EasyEventStatusType.RUNNING);
        doReturn(EasyEventTypeEnum.INSTALL_REPOSITORY).when(event).getType();
        doReturn(List.of("a", "b", "c")).when(event).getPlannedExtensions();
        final List<EasyEventModel> events = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            events.add(event(i < done ? EasyEventStatusType.SUCCESS : EasyEventStatusType.RUNNING));
        }
        doReturn(events).when(event).getExtensionEvents();

        assertEquals(expected, easyEventService.getCompletionProgress(event));
    }


    // =========================================================================
    // getLatestUpdateEvent
    // =========================================================================

    @Test
    @DisplayName("getLatestUpdateEvent returns the last update, not a later event of another type")
    void getLatestUpdateEvent() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        final EasyEventModel first = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(first).getType();
        doReturn(new java.util.Date(1000)).when(first).getStart();
        final EasyEventModel second = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(second).getType();
        doReturn(new java.util.Date(2000)).when(second).getStart();
        final EasyEventModel installation = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(installation).getType();
        doReturn(List.of(second, installation, first)).when(repository).getEvents();

        assertEquals(second, easyEventService.getLatestUpdateEvent(repository));
    }

    @Test
    @DisplayName("getLatestUpdateEvent returns null when the repository was never updated")
    void getLatestUpdateEventNeverUpdated() {
        assertNull(easyEventService.getLatestUpdateEvent(mock(EasyRepositoryModel.class)));
    }
}
