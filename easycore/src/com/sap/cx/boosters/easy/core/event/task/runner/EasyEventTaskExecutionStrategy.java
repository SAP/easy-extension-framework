package com.sap.cx.boosters.easy.core.event.task.runner;

import de.hybris.platform.task.RetryLaterException;
import de.hybris.platform.task.TaskModel;
import de.hybris.platform.task.TaskRunner;
import de.hybris.platform.task.TaskService;
import de.hybris.platform.task.impl.DefaultTaskExecutionStrategy;
import de.hybris.platform.task.logging.TaskLoggingCtx;

/**
 * Runs the task of an easy event without a transaction. By default, the task engine runs a task in one transaction. An installation
 * must not run in it: an ImpEx script can start work in other threads, for example a catalog synchronization, and wait for it. These
 * threads do not see what is not committed yet, or wait for its locks, so that the installation never ends.
 */
public class EasyEventTaskExecutionStrategy extends DefaultTaskExecutionStrategy {

    @Override
    public void run(final TaskService taskService, final TaskRunner<TaskModel> runner, final TaskModel task) throws RetryLaterException {
        final TaskLoggingCtx loggingContext = runner.initLoggingCtx(task);
        try {
            runner.run(taskService, task);
        } finally {
            runner.stopLoggingCtx(loggingContext);
        }
    }
}
