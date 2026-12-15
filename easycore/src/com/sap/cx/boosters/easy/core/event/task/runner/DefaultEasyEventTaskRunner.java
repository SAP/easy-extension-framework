package com.sap.cx.boosters.easy.core.event.task.runner;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.processor.EasyLocalEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.session.SessionExecutionBody;
import de.hybris.platform.servicelayer.session.SessionService;
import de.hybris.platform.task.RetryLaterException;
import de.hybris.platform.task.TaskModel;
import de.hybris.platform.task.TaskRunner;
import de.hybris.platform.task.TaskService;
import org.apache.commons.lang3.BooleanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;

import static de.hybris.platform.servicelayer.internal.model.impl.DefaultModelService.ENABLE_TRANSACTIONAL_SAVES;

public class DefaultEasyEventTaskRunner implements TaskRunner<TaskModel> {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyEventTaskRunner.class);

    private EasyEventProcessor easyExtensionEventProcessor;

    private EasyLocalEventService easyLocalEventService;

    private EasyEventService easyEventService;

    private EasyLocalEventProcessor easyLocalEventProcessor;

    private ModelService modelService;

    private EasyLogger easyLogger;

    private SessionService sessionService;

    /**
     * @param taskService the task Service
     * @param task        the task to perform
     * @throws RetryLaterException if execution fails
     */
    @Override
    public void run(final TaskService taskService, final TaskModel task) throws RetryLaterException {
        LOG.info("Running Event Task executed for easy event.");
        final EasyEventModel event = (EasyEventModel) task.getContextItem();
        // Disable transactions if enabled and then execute task without transactions
        sessionService.executeInLocalView(new SessionExecutionBody() {
            @Override
            public void executeWithoutResult() {
                EasyLocalEventModel localEvent = null;
                final Boolean transactionsEnabled = sessionService.getAttribute(ENABLE_TRANSACTIONAL_SAVES);
                try {
                    if (BooleanUtils.isTrue(transactionsEnabled)) {
                        modelService.disableTransactions();
                    }
                    final EasyEventModel globalEvent = easyEventService.updateMasterNodeInfo(event);
                    localEvent = easyLocalEventService.createEvent(globalEvent);
                    LOG.info("Processing local event '{}' on current node.", localEvent.getCode());
                    easyLocalEventProcessor.process(localEvent);
                    LOG.info("Processed local event '{}' on current node.", localEvent.getCode());
                    LOG.info("Notifying remaining cluster nodes to process the easy event '{}'.", globalEvent.getCode());
                    easyExtensionEventProcessor.publishOnRemainingNodes(globalEvent);
                } catch (ValidationException exception) {
                    LOG.error("Error occurred while processing event!", exception);
                    if (null != localEvent) {
                        this.logError(localEvent, EasyExtensionTaskType.VALIDATION, exception);
                    }
                } catch (Exception exception) {
                    LOG.error("Error occurred while processing event!", exception);
                    if (null != localEvent) {
                        this.logError(localEvent, EasyExtensionTaskType.GENERIC, exception);
                    }
                } finally {
                    if (BooleanUtils.isTrue(transactionsEnabled)) {
                        modelService.enableTransactions();
                    }
                }
                LOG.info("Finished running Event Task executed for easy event.");
            }

            private void logError(final EasyLocalEventModel localEvent, final EasyExtensionTaskType taskType, final Throwable exception) {
                if (null != localEvent.getCode()) {
                    easyLogger.logStart(localEvent, taskType);
                    easyLogger.logError(localEvent, taskType, exception);
                    easyLogger.logEnd(localEvent, taskType);
                }
            }

        }, event.getUser());
    }

    /**
     * @param taskService the task Service
     * @param task        the task to perform
     * @param throwable   error to handle
     */
    @Override
    public void handleError(final TaskService taskService, final TaskModel task, final Throwable throwable) {
        final EasyEventModel event = (EasyEventModel) task.getContextItem();
        LOG.error("Easy Event Task failed to execute for event: {}.", event.getCode(), throwable);
    }

    public void setEasyExtensionEventProcessor(final EasyEventProcessor easyExtensionEventProcessor) {
        this.easyExtensionEventProcessor = easyExtensionEventProcessor;
    }

    public void setEasyLocalEventService(final EasyLocalEventService easyLocalEventService) {
        this.easyLocalEventService = easyLocalEventService;
    }

    public void setEasyLocalEventProcessor(final EasyLocalEventProcessor easyLocalEventProcessor) {
        this.easyLocalEventProcessor = easyLocalEventProcessor;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyLogger(final EasyLogger easyLogger) {
        this.easyLogger = easyLogger;
    }

    public void setSessionService(final SessionService sessionService) {
        this.sessionService = sessionService;
    }

    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }
}
