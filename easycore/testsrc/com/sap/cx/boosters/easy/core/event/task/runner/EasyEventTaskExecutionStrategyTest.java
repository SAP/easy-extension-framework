package com.sap.cx.boosters.easy.core.event.task.runner;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.task.TaskModel;
import de.hybris.platform.task.TaskRunner;
import de.hybris.platform.task.TaskService;
import de.hybris.platform.task.logging.TaskLoggingCtx;
import de.hybris.platform.tx.Transaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
@ExtendWith(MockitoExtension.class)
class EasyEventTaskExecutionStrategyTest {

    private final EasyEventTaskExecutionStrategy strategy = new EasyEventTaskExecutionStrategy();

    @Mock
    private TaskService taskService;
    @Mock
    private TaskRunner<TaskModel> runner;
    @Mock
    private TaskModel task;
    @Mock
    private TaskLoggingCtx loggingContext;

    @Test
    void run_startsNoTransaction() throws Exception {
        when(runner.initLoggingCtx(task)).thenReturn(loggingContext);

        try (MockedStatic<Transaction> transaction = mockStatic(Transaction.class)) {
            strategy.run(taskService, runner, task);
            transaction.verifyNoInteractions();
        }

        final InOrder order = inOrder(runner);
        order.verify(runner).initLoggingCtx(task);
        order.verify(runner).run(taskService, task);
        order.verify(runner).stopLoggingCtx(loggingContext);
    }

    @Test
    void run_failure_isPassedOn() throws Exception {
        final IllegalStateException failure = new IllegalStateException("failed");
        when(runner.initLoggingCtx(task)).thenReturn(loggingContext);
        doThrow(failure).when(runner).run(taskService, task);

        assertSame(failure, assertThrows(IllegalStateException.class, () -> strategy.run(taskService, runner, task)));

        verify(runner).stopLoggingCtx(loggingContext);
    }
}
