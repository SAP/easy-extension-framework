package com.sap.cx.boosters.easy.core.event.service;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.configurer.EasyEventConfigurer;
import com.sap.cx.boosters.easy.core.event.service.impl.DefaultEasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.locking.ItemLockedForProcessingException;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Calendar;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyEventServiceTest {

    @InjectMocks
    private EasyEventService easyEventService;

    @Mock
    private ModelService modelService;

    @Mock
    private EasyEventConfigurer easyEventConfigurer;

    @Before
    public void setUp() throws Exception {
        easyEventService = new DefaultEasyEventService();
        openMocks(this).close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void getLatestEventForExtensionNullExtension() {
        easyEventService.getLatestEventForExtension(null);
    }

    @Test
    public void getLatestEventForExtension() {
        Calendar calendar = Calendar.getInstance();
        EasyExtensionModel extension = mock(EasyExtensionModel.class);

        EasyEventModel event1 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 1);
        doReturn(calendar.getTime()).when(event1).getStart();

        EasyEventModel event2 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 2);
        doReturn(calendar.getTime()).when(event2).getStart();

        EasyEventModel event3 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 3);
        doReturn(calendar.getTime()).when(event3).getStart();
        doReturn(extension).when(event1).getExtension();

        doReturn(List.of(event1, event2, event3)).when(extension).getEvents();

        assertEquals(event3, easyEventService.getLatestEventForExtension(extension));
    }

    @Test
    public void getLatestEventForExtension_NoEvent() {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);

        doReturn(Collections.emptyList()).when(extension).getEvents();

        assertNull(easyEventService.getLatestEventForExtension(extension));
    }

    @Test(expected = IllegalArgumentException.class)
    public void getLatestEventForExtensionNullRepository() {
        easyEventService.getLatestEventForRepository(null);
    }

    @Test
    public void getLatestEventForRepository() {
        Calendar calendar = Calendar.getInstance();
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);

        EasyEventModel event1 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 1);
        doReturn(calendar.getTime()).when(event1).getStart();

        EasyEventModel event2 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 2);
        doReturn(calendar.getTime()).when(event2).getStart();

        EasyEventModel event3 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 3);
        doReturn(calendar.getTime()).when(event3).getStart();

        doReturn(List.of(event1, event2, event3)).when(repository).getEvents();

        assertEquals(event3, easyEventService.getLatestEventForRepository(repository));
    }

    @Test
    public void getLatestEventForRepository_ExtensionEventsExist() {
        Calendar calendar = Calendar.getInstance();
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);

        EasyEventModel event1 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 1);
        doReturn(calendar.getTime()).when(event1).getStart();
        doReturn(extension).when(event1).getExtension();

        EasyEventModel event2 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 2);
        doReturn(calendar.getTime()).when(event2).getStart();

        EasyEventModel event3 = mock(EasyEventModel.class);
        calendar.set(2023, Calendar.OCTOBER, 3);
        doReturn(calendar.getTime()).when(event3).getStart();
        doReturn(extension).when(event3).getExtension();

        doReturn(List.of(event1, event2, event3)).when(repository).getEvents();

        assertEquals(event2, easyEventService.getLatestEventForRepository(repository));
    }

    @Test
    public void getLatestEventForRepositoryNoEvent() {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);

        doReturn(Collections.emptyList()).when(repository).getEvents();

        assertNull(easyEventService.getLatestEventForRepository(repository));
    }

    @Test(expected = IllegalArgumentException.class)
    public void createEventUpdateRepositoryNullRepository() {
        easyEventService.createEvent((EasyRepositoryModel) null, EasyEventTypeEnum.UPDATE_REPOSITORY);
    }

    @Test(expected = IllegalArgumentException.class)
    public void createEventEventTypeNull() {
        easyEventService.createEvent((EasyRepositoryModel) null, EasyEventTypeEnum.UPDATE_REPOSITORY);
    }

    @Test(expected = IllegalArgumentException.class)
    public void createEventInstallNullExtension() {
        easyEventService.createEvent((EasyExtensionModel) null, EasyEventTypeEnum.INSTALL_EXTENSION);
    }

    @Test(expected = IllegalArgumentException.class)
    public void createEventReInstallNullExtension() {
        easyEventService.createEvent((EasyRepositoryModel) null, EasyEventTypeEnum.REINSTALL_EXTENSION);
    }

    @Test(expected = IllegalArgumentException.class)
    public void createEventForExtensionEventTypeNull() {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        easyEventService.createEvent(extension, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void createEventUnInstallNullExtension() {
        easyEventService.createEvent((EasyRepositoryModel) null, EasyEventTypeEnum.UNINSTALL_EXTENSION);
    }

    @Test(expected = ItemLockedForProcessingException.class)
    public void createEventUpdateRepositoryExistingRunningEventExists() {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);

        EasyEventModel existingEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.RUNNING).when(existingEvent).getStatus();
        doReturn(List.of(existingEvent)).when(repository).getEvents();
        doReturn(repository).when(existingEvent).getRepository();

        easyEventService.createEvent(repository, EasyEventTypeEnum.UPDATE_REPOSITORY);
    }

    @Test(expected = ItemLockedForProcessingException.class)
    public void createEventInstallExtensionExistingRunningEventExists() {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(extension).getRepository();

        EasyEventModel existingRepositoryEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingRepositoryEvent).getStatus();
        doReturn(List.of(existingRepositoryEvent)).when(repository).getEvents();
        doReturn(repository).when(existingRepositoryEvent).getRepository();

        EasyEventModel existingExtensionEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.RUNNING).when(existingExtensionEvent).getStatus();
        doReturn(extension).when(existingExtensionEvent).getExtension();
        doReturn(repository).when(existingExtensionEvent).getRepository();
        doReturn(List.of(existingExtensionEvent)).when(extension).getEvents();


        easyEventService.createEvent(extension, EasyEventTypeEnum.INSTALL_EXTENSION);
    }

    @Test
    public void createEventUpdateRepository() {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);

        EasyEventModel existingEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingEvent).getStatus();
        doReturn(List.of(existingEvent)).when(repository).getEvents();
        doReturn(repository).when(existingEvent).getRepository();

        EasyEventModel newEvent = mock(EasyEventModel.class);
        doReturn(newEvent).when(modelService).create(EasyEventModel.class);
        doNothing().when(modelService).save(any());

        doNothing().when(easyEventConfigurer).configure(newEvent);

        assertNotNull(easyEventService.createEvent(repository, EasyEventTypeEnum.UPDATE_REPOSITORY));
        verify(newEvent, atMostOnce()).setRepository(repository);
        verify(newEvent, atMostOnce()).setType(EasyEventTypeEnum.UPDATE_REPOSITORY);
    }

    @Test
    public void createEventInstallExtension() {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(repository).when(extension).getRepository();

        EasyEventModel existingRepositoryEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingRepositoryEvent).getStatus();
        doReturn(repository).when(existingRepositoryEvent).getRepository();

        EasyEventModel existingExtensionEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingExtensionEvent).getStatus();
        doReturn(List.of(existingExtensionEvent)).when(extension).getEvents();
        doReturn(repository).when(existingExtensionEvent).getRepository();
        doReturn(extension).when(existingExtensionEvent).getExtension();

        doReturn(List.of(existingRepositoryEvent, existingExtensionEvent)).when(repository).getEvents();

        EasyEventModel newEvent = mock(EasyEventModel.class);
        doReturn(newEvent).when(modelService).create(EasyEventModel.class);
        doNothing().when(modelService).save(any());

        doNothing().when(easyEventConfigurer).configure(newEvent);

        assertNotNull(easyEventService.createEvent(extension, EasyEventTypeEnum.INSTALL_EXTENSION));
        verify(newEvent, atMostOnce()).setRepository(repository);
        verify(newEvent, atMostOnce()).setExtension(extension);
        verify(newEvent, atMostOnce()).setType(EasyEventTypeEnum.INSTALL_EXTENSION);
    }

    @Test
    public void createEventReInstallExtension() {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(repository).when(extension).getRepository();

        EasyEventModel existingRepositoryEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingRepositoryEvent).getStatus();
        doReturn(repository).when(existingRepositoryEvent).getRepository();

        EasyEventModel existingExtensionEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingExtensionEvent).getStatus();
        doReturn(List.of(existingExtensionEvent)).when(extension).getEvents();
        doReturn(repository).when(existingExtensionEvent).getRepository();
        doReturn(extension).when(existingExtensionEvent).getExtension();

        doReturn(List.of(existingRepositoryEvent, existingExtensionEvent)).when(repository).getEvents();

        EasyEventModel newEvent = mock(EasyEventModel.class);
        doReturn(newEvent).when(modelService).create(EasyEventModel.class);
        doNothing().when(modelService).save(any());

        doNothing().when(easyEventConfigurer).configure(newEvent);

        assertNotNull(easyEventService.createEvent(extension, EasyEventTypeEnum.REINSTALL_EXTENSION));
        verify(newEvent, atMostOnce()).setRepository(repository);
        verify(newEvent, atMostOnce()).setExtension(extension);
        verify(newEvent, atMostOnce()).setType(EasyEventTypeEnum.REINSTALL_EXTENSION);
    }

    @Test
    public void createEventUnInstallExtension() {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(repository).when(extension).getRepository();

        EasyEventModel existingRepositoryEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingRepositoryEvent).getStatus();
        doReturn(repository).when(existingRepositoryEvent).getRepository();

        EasyEventModel existingExtensionEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(existingExtensionEvent).getStatus();
        doReturn(List.of(existingExtensionEvent)).when(extension).getEvents();
        doReturn(repository).when(existingExtensionEvent).getRepository();
        doReturn(extension).when(existingExtensionEvent).getExtension();

        doReturn(List.of(existingRepositoryEvent, existingExtensionEvent)).when(repository).getEvents();

        EasyEventModel newEvent = mock(EasyEventModel.class);
        doReturn(newEvent).when(modelService).create(EasyEventModel.class);
        doNothing().when(modelService).save(any());

        doNothing().when(easyEventConfigurer).configure(newEvent);

        assertNotNull(easyEventService.createEvent(extension, EasyEventTypeEnum.UNINSTALL_EXTENSION));
        verify(newEvent, atMostOnce()).setRepository(repository);
        verify(newEvent, atMostOnce()).setExtension(extension);
        verify(newEvent, atMostOnce()).setType(EasyEventTypeEnum.UNINSTALL_EXTENSION);
    }

    @Test
    public void testCreateEvent() {
    }
}