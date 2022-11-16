/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.easycore.cng.validation;

import static org.zkoss.util.resource.Labels.getLabel;

import java.io.IOException;
import java.util.Map;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import org.assertj.core.util.Arrays;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.hybris.backoffice.widgets.notificationarea.event.NotificationEventTypes;
import com.hybris.cockpitng.config.jaxb.wizard.CustomType;
import com.hybris.cockpitng.util.notifications.NotificationService;
import com.hybris.cockpitng.util.notifications.event.NotificationEvent;
import com.hybris.cockpitng.widgets.configurableflow.FlowActionHandler;
import com.hybris.cockpitng.widgets.configurableflow.FlowActionHandlerAdapter;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;


/**
 * Validation handler used for {@link RepositoryModel} creation in Backoffice.
 *
 */
public class RepositoryValidationHandler implements FlowActionHandler
{
	public static final String NEW_CLIENT_ACTIVE_GRACE_PERIOD = "apiregistry_backoffice_resetCredentialsForm.newClientActiveGrace";
	public static final String NEW_CLIENT_ACTIVE = "apiregistry_backoffice_resetCredentialsForm.newClientActive";
	public static final String INVALID_CLIENT_ID = "apiregistry_backoffice_resetCredentialsForm.invalidClientId";
	public static final String SOME_DESTINATIONS_FAILED = "apiregistry_backoffice_resetCredentialsForm.someDestinationsFailed";
	public static final String ALL_DESTINATIONS_SUCCESS = "apiregistry_backoffice_resetCredentialsForm.allDestinationsRegistered";
	public static final String NO_DESTINATIONS_FOR_OAUTH_CLIENT = "apiregistry_backoffice_resetCredentialsForm.noDestinationsForOauthClient";
	public static final String NO_DETAILS = "apiregistry_backoffice_resetCredentialsForm.noOAuthDetails";
	public static final String REGISTRATION_FAILED_WEBSERVICES_DELIMITER = ", ";


	private static final Logger LOG = LoggerFactory.getLogger(RepositoryValidationHandler.class);

	private final NotificationService notificationService;
	private final EasyGitService easyGitService;

	public RepositoryValidationHandler(final NotificationService notificationService, final EasyGitService easyGitService)
	{
		this.notificationService = notificationService;
		this.easyGitService = easyGitService;
	}

	@Override
	public void perform(final CustomType customType, final FlowActionHandlerAdapter adapter, final Map<String, String> parameters)
	{
		final RepositoryModel target = adapter.getWidgetInstanceManager().getModel().getValue("newItem", RepositoryModel.class);
		final String url = target.getURL();
		final String branch = target.getBranch();
		final String login = target.getLogin();
		final String secret = target.getSecret();

		try
		{
			if (LOG.isInfoEnabled())
			{
				LOG.info(String.format("validating connection with git repository: url: %s, branch: %s", url, branch));
			}
			target.setValidated(Boolean.FALSE);
			final GIT_STATUS result = easyGitService.validate(url, branch, login, secret);
			if (GIT_STATUS.DONE.equals(result))
			{
				target.setValidated(Boolean.TRUE);
				if (LOG.isInfoEnabled())
				{
					LOG.info(String.format("OK connection to git repository: url: %s, branch: %s", url, branch));
				}
				getNotificationService().notifyUser(adapter.getWidgetInstanceManager(), EasyCoreConstants.CONFIG_EASY_BO_VALIDATION,
						NotificationEvent.Level.SUCCESS, getLabel(EasyCoreConstants.CONFIG_EASY_BO_VALIDATION_OK));
				adapter.done();
			}
			else
			{
				if (LOG.isWarnEnabled())
				{
					LOG.warn(String.format("NOK connection to git repository. Error: %s url: %s, branch: %s", result, url, branch));
				}

				getNotificationService().notifyUser(
						getNotificationService().getWidgetNotificationSource(adapter.getWidgetInstanceManager()),
						NotificationEventTypes.EVENT_TYPE_OBJECT_CREATION, NotificationEvent.Level.FAILURE,
						getLabel(EasyCoreConstants.CONFIG_EASY_BO_VALIDATION_ERROR, Arrays.array(result)));
			}

		}
		catch (EasyCoreException e)
		{
			getNotificationService().notifyUser(adapter.getWidgetInstanceManager(), EasyCoreConstants.CONFIG_EASY_BO_VALIDATION,
					NotificationEvent.Level.FAILURE, getLabel(EasyCoreConstants.CONFIG_EASY_BO_VALIDATION_ERROR), e);


		}
		adapter.getWidgetInstanceManager().getModel().setValue("newItem", target);
	}

	/**
	 * @return the easyGitService
	 */
	public EasyGitService getEasyGitService()
	{
		return easyGitService;
	}

	protected NotificationService getNotificationService()
	{
		return notificationService;
	}
}
