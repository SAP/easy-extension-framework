/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.cng.validation;

import com.hybris.cockpitng.config.jaxb.wizard.CustomType;
import com.hybris.cockpitng.util.notifications.NotificationService;
import com.hybris.cockpitng.util.notifications.event.NotificationEvent;
import com.hybris.cockpitng.util.notifications.event.NotificationEventTypes;
import com.hybris.cockpitng.widgets.configurableflow.FlowActionHandler;
import com.hybris.cockpitng.widgets.configurableflow.FlowActionHandlerAdapter;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

import static org.zkoss.util.resource.Labels.getLabel;


/**
 * Validation handler used for {@link EasyGitRepositoryModel} creation in Backoffice.
 */
public class RepositoryValidationHandler implements FlowActionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(RepositoryValidationHandler.class);

    private final NotificationService notificationService;
    private final EasyGitService easyGitService;

    public RepositoryValidationHandler(final NotificationService notificationService, final EasyGitService easyGitService) {
        this.notificationService = notificationService;
        this.easyGitService = easyGitService;
    }

    @Override
    public void perform(final CustomType customType, final FlowActionHandlerAdapter adapter, final Map<String, String> parameters) {
        final EasyGitRepositoryModel target = adapter.getWidgetInstanceManager().getModel().getValue("newItem",
                EasyGitRepositoryModel.class);
        final String url = target.getUrl();
        final String branch = target.getBranch();
        final String login = target.getLogin();
        final String secret = target.getSecret();

        try {
            if (LOG.isInfoEnabled()) {
                LOG.info(String.format("validating connection with git repository: url: %s, branch: %s", url, branch));
            }
            target.setValidated(Boolean.FALSE);
            final GIT_STATUS result = easyGitService.validate(url, branch, login, secret);
            if (GIT_STATUS.DONE.equals(result)) {
                target.setValidated(Boolean.TRUE);
                if (LOG.isInfoEnabled()) {
                    LOG.info(String.format("OK connection to git repository: url: %s, branch: %s", url, branch));
                }
                getNotificationService().notifyUser(adapter.getWidgetInstanceManager(), NotificationEventTypes.EVENT_TYPE_GENERAL,
                        NotificationEvent.Level.SUCCESS, getLabel(EasyCoreConstants.CONFIG_EASY_BO_VALIDATION_OK));
                adapter.done();
            } else {
                if (LOG.isWarnEnabled()) {
                    LOG.warn(String.format("NOK connection to git repository. Error: %s url: %s, branch: %s", result, url, branch));
                }
                getNotificationService().notifyUser(adapter.getWidgetInstanceManager(), NotificationEventTypes.EVENT_TYPE_GENERAL,
                        NotificationEvent.Level.FAILURE, getLabel(EasyCoreConstants.CONFIG_EASY_BO_VALIDATION_ERROR), result);
            }

        } catch (EasyCoreException e) {
            getNotificationService().notifyUser(adapter.getWidgetInstanceManager(), NotificationEventTypes.EVENT_TYPE_GENERAL,
                    NotificationEvent.Level.FAILURE, getLabel(EasyCoreConstants.CONFIG_EASY_BO_VALIDATION_ERROR), e);
        }
        adapter.getWidgetInstanceManager().getModel().setValue("newItem", target);
    }

    /**
     * @return the easyGitService
     */
    public EasyGitService getEasyGitService() {
        return easyGitService;
    }

    protected NotificationService getNotificationService() {
        return notificationService;
    }
}
