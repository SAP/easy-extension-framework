package com.sap.cx.boosters.easy.core.event.task.scheduler;

import com.sap.cx.boosters.easy.core.event.EasyInstallerEvent;
import com.sap.cx.boosters.easy.core.event.task.scheduler.impl.DefaultEasyEventTaskScheduler;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.task.TaskModel;
import de.hybris.platform.task.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultEasyEventTaskScheduler Tests")
class EasyEventTaskSchedulerTest {

    private static final String RUNNER_BEAN_ID   = "easyEventTaskRunner";
    private static final String MASTER_NODE_GROUP = "backgroundProcessing";
    private static final String EVENT_CODE        = "TEST-EVENT-001";

    @Mock
    private ModelService modelService;

    @Mock
    private TaskService taskService;

    @Mock
    private EventService eventService;

    // Built manually so we can toggle legacyProcessingMode per test
    private DefaultEasyEventTaskScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new DefaultEasyEventTaskScheduler();
        scheduler.setModelService(modelService);
        scheduler.setTaskService(taskService);
        scheduler.setEventService(eventService);
        scheduler.setEasyEventTaskRunnerBeanId(RUNNER_BEAN_ID);
        scheduler.setMasterNodeGroup(MASTER_NODE_GROUP);
    }

    // =========================================================================
    // schedule(null) — guard
    // =========================================================================

    @Test
    @DisplayName("schedule(null) throws NullPointerException (event code accessed unconditionally in legacy mode)")
    void scheduleNullEventLegacyMode() {
        scheduler.setLegacyProcessingMode(true);
        assertThrows(NullPointerException.class, () -> scheduler.schedule(null));
    }

    // =========================================================================
    // schedule() — task-based mode (legacyProcessingMode = false)
    // =========================================================================

    @Test
    @DisplayName("schedule() in task mode creates a TaskModel, sets all fields and calls taskService.scheduleTask()")
    void scheduleInTaskMode() {
        scheduler.setLegacyProcessingMode(false);

        final TaskModel task = mock(TaskModel.class);
        doReturn(task).when(modelService).create(TaskModel.class);

        final EasyEventModel easyEvent = mock(EasyEventModel.class);
        scheduler.schedule(easyEvent);

        verify(task, times(1)).setContextItem(easyEvent);
        verify(task, times(1)).setExecutionDate(any(Date.class));
        verify(task, times(1)).setRunnerBean(RUNNER_BEAN_ID);
        verify(task, times(1)).setNodeGroup(MASTER_NODE_GROUP);
        verify(taskService, times(1)).scheduleTask(task);
        verifyNoInteractions(eventService);
    }

    @Test
    @DisplayName("schedule() in task mode sets a non-null execution date")
    void scheduleInTaskModeSetsNonNullExecutionDate() {
        scheduler.setLegacyProcessingMode(false);

        final TaskModel task = mock(TaskModel.class);
        doReturn(task).when(modelService).create(TaskModel.class);

        scheduler.schedule(mock(EasyEventModel.class));

        final ArgumentCaptor<Date> dateCaptor = ArgumentCaptor.forClass(Date.class);
        verify(task).setExecutionDate(dateCaptor.capture());
        assertNotNull(dateCaptor.getValue(), "Execution date must not be null");
    }

    @Test
    @DisplayName("schedule() in task mode does not call eventService.publishEvent()")
    void scheduleInTaskModeDoesNotPublishEvent() {
        scheduler.setLegacyProcessingMode(false);

        final TaskModel task = mock(TaskModel.class);
        doReturn(task).when(modelService).create(TaskModel.class);

        scheduler.schedule(mock(EasyEventModel.class));

        verifyNoInteractions(eventService);
    }

    // =========================================================================
    // schedule() — legacy mode (legacyProcessingMode = true)
    // =========================================================================

    @Test
    @DisplayName("schedule() in legacy mode publishes an EasyInstallerEvent and does not create a TaskModel")
    void scheduleInLegacyMode() {
        scheduler.setLegacyProcessingMode(true);

        final EasyEventModel easyEvent = mock(EasyEventModel.class);
        doReturn(EVENT_CODE).when(easyEvent).getCode();

        scheduler.schedule(easyEvent);

        final ArgumentCaptor<EasyInstallerEvent> captor = ArgumentCaptor.forClass(EasyInstallerEvent.class);
        verify(eventService, times(1)).publishEvent(captor.capture());

        final EasyInstallerEvent published = captor.getValue();
        assertEquals(MASTER_NODE_GROUP, published.getMasterNodeGroup(),
                "Published event must carry the configured master node group");
        assertEquals(EVENT_CODE, published.getEventId(),
                "Published event must carry the event code");

        verifyNoInteractions(taskService);
        verify(modelService, never()).create(any(Class.class));
    }

    // =========================================================================
    // schedule() — parameterized: bean ID and node group are forwarded correctly
    // for any configured value (task mode only)
    // =========================================================================

    @ParameterizedTest(name = "schedule() forwards runnerBean=''{0}'' to the TaskModel")
    @ValueSource(strings = {"easyEventTaskRunner", "customRunner", "anotherBean"})
    @DisplayName("schedule() in task mode forwards the configured runnerBean to the TaskModel")
    void scheduleForwardsRunnerBeanId(final String runnerBeanId) {
        scheduler.setLegacyProcessingMode(false);
        scheduler.setEasyEventTaskRunnerBeanId(runnerBeanId);

        final TaskModel task = mock(TaskModel.class);
        doReturn(task).when(modelService).create(TaskModel.class);

        scheduler.schedule(mock(EasyEventModel.class));

        verify(task, times(1)).setRunnerBean(runnerBeanId);
    }

    @ParameterizedTest(name = "schedule() forwards nodeGroup=''{0}'' to the TaskModel")
    @ValueSource(strings = {"backgroundProcessing", "masterNode", "clusterGroup"})
    @DisplayName("schedule() in task mode forwards the configured nodeGroup to the TaskModel")
    void scheduleForwardsMasterNodeGroup(final String nodeGroup) {
        scheduler.setLegacyProcessingMode(false);
        scheduler.setMasterNodeGroup(nodeGroup);

        final TaskModel task = mock(TaskModel.class);
        doReturn(task).when(modelService).create(TaskModel.class);

        scheduler.schedule(mock(EasyEventModel.class));

        verify(task, times(1)).setNodeGroup(nodeGroup);
    }

    @ParameterizedTest(name = "schedule() in legacy mode publishes event with masterNodeGroup=''{0}''")
    @ValueSource(strings = {"backgroundProcessing", "masterNode", "clusterGroup"})
    @DisplayName("schedule() in legacy mode publishes EasyInstallerEvent with the configured masterNodeGroup")
    void scheduleInLegacyModeForwardsMasterNodeGroup(final String nodeGroup) {
        scheduler.setLegacyProcessingMode(true);
        scheduler.setMasterNodeGroup(nodeGroup);

        final EasyEventModel easyEvent = mock(EasyEventModel.class);
        doReturn(EVENT_CODE).when(easyEvent).getCode();

        scheduler.schedule(easyEvent);

        final ArgumentCaptor<EasyInstallerEvent> captor = ArgumentCaptor.forClass(EasyInstallerEvent.class);
        verify(eventService, times(1)).publishEvent(captor.capture());
        assertEquals(nodeGroup, captor.getValue().getMasterNodeGroup());
    }
}

