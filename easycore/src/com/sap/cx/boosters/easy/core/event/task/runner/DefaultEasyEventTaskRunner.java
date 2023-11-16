package com.sap.cx.boosters.easy.core.event.task.runner;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.processor.EasyLocalEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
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

import javax.validation.ValidationException;

import static de.hybris.platform.servicelayer.internal.model.impl.DefaultModelService.ENABLE_TRANSACTIONAL_SAVES;

public class DefaultEasyEventTaskRunner implements TaskRunner<TaskModel> {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyEventTaskRunner.class);

    private EasyEventProcessor easyExtensionEventProcessor;

    private EasyLocalEventService easyLocalEventService;

    private EasyLocalEventProcessor easyLocalEventProcessor;

    private ModelService modelService;

    private ClusterService clusterService;

    private EasyLogger easyLogger;

    private String masterNodeGroup;

    private SessionService sessionService;

    /**
     * @param taskService the task Service
     * @param task        the task to perform
     * @throws RetryLaterException if execution fails
     */
    @Override
    public void run(TaskService taskService, TaskModel task) throws RetryLaterException {
        LOG.info("Running Event Task executed for easy event.");
        EasyEventModel event = (EasyEventModel) task.getContextItem();
        // Disable transactions if enabled and then execute task without transactions
        sessionService.executeInLocalView(new SessionExecutionBody() {
            @Override
            public void executeWithoutResult() {
                EasyLocalEventModel localEvent = null;
                Boolean transactionsEnabled = sessionService.getAttribute(ENABLE_TRANSACTIONAL_SAVES);
                try {
                    if (BooleanUtils.isTrue(transactionsEnabled)) {
                        modelService.disableTransactions();
                    }

                    this.setNodeInfo(event);
                    localEvent = easyLocalEventService.createEvent(event);
                    LOG.info("Processing local event '{}' on current node.", localEvent.getCode());
                    easyLocalEventProcessor.process(localEvent);
                    LOG.info("Processed local event '{}' on current node.", localEvent.getCode());
                    LOG.info("Notifying remaining cluster nodes to process the easy event '{}'.", event.getCode());
                    easyExtensionEventProcessor.publishOnRemainingNodes(event);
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

            private void logError(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType, Throwable exception) {
                if (null != localEvent.getCode()) {
                    easyLogger.logStart(localEvent, taskType);
                    easyLogger.logError(localEvent, taskType, exception);
                    easyLogger.logEnd(localEvent, taskType);
                }
            }

            private void setNodeInfo(EasyEventModel event) {
                if (clusterService.isClusteringEnabled()) {
                    event.setMasterNodeId(String.valueOf(clusterService.getClusterId()));
                    if (clusterService.getClusterGroups().contains(masterNodeGroup)) {
                        event.setMasterNodeType(masterNodeGroup);
                    } else {
                        event.setMasterNodeType(clusterService.getClusterGroups().iterator().next());
                    }
                }
                modelService.save(event);
                modelService.refresh(event);
            }
        }, event.getUser());
    }

    /**
     * @param taskService the task Service
     * @param task        the task to perform
     * @param throwable   error to handle
     */
    @Override
    public void handleError(TaskService taskService, TaskModel task, Throwable throwable) {
        EasyEventModel event = (EasyEventModel) task.getContextItem();
        LOG.error("Easy Event Task failed to execute for event: {}.", event.getCode(), throwable);
    }

    public void setEasyExtensionEventProcessor(EasyEventProcessor easyExtensionEventProcessor) {
        this.easyExtensionEventProcessor = easyExtensionEventProcessor;
    }

    public void setEasyLocalEventService(EasyLocalEventService easyLocalEventService) {
        this.easyLocalEventService = easyLocalEventService;
    }

    public void setEasyLocalEventProcessor(EasyLocalEventProcessor easyLocalEventProcessor) {
        this.easyLocalEventProcessor = easyLocalEventProcessor;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setEasyLogger(EasyLogger easyLogger) {
        this.easyLogger = easyLogger;
    }

    public void setMasterNodeGroup(String masterNodeGroup) {
        this.masterNodeGroup = masterNodeGroup;
    }

    public void setSessionService(SessionService sessionService) {
        this.sessionService = sessionService;
    }
}
