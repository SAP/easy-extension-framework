/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.widgets;

import com.hybris.cockpitng.annotations.SocketEvent;
import com.hybris.cockpitng.annotations.ViewEvent;
import com.hybris.cockpitng.util.DefaultWidgetController;
import com.hybris.cockpitng.util.notifications.NotificationService;
import com.hybris.cockpitng.util.notifications.event.NotificationEvent;
import com.sap.cx.boosters.easyrest.model.EasyRestApiClientModel;
import com.sap.cx.boosters.easyrest.service.EasyApiKeyService;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.select.annotation.Wire;
import org.zkoss.zk.ui.select.annotation.WireVariable;
import org.zkoss.zk.ui.util.Clients;
import org.zkoss.zul.Button;
import org.zkoss.zul.Div;
import org.zkoss.zul.Label;
import org.zkoss.zul.Textbox;

import java.util.Date;

public class EasyRestApiKeyViewerController extends DefaultWidgetController {

    private static final String SOCKET_SHOW_API_KEYS = "showApiKeys";
    private static final String PRIMARY_KEY_COPY_BUTTON = "primaryKeyCopyButton";
    private static final String SECONDARY_KEY_COPY_BUTTON = "secondaryKeyCopyButton";
    private static final String PRIMARY_KEY_VIEW_TOGGLE_BUTTON = "primaryKeyToggleViewButton";
    private static final String SECONDARY_KEY_VIEW_TOGGLE_BUTTON = "secondaryKeyToggleViewButton";
    private static final String PRIMARY_KEY_RADIO = "primaryApiKeyRadio";
    private static final String SECONDARY_KEY_RADIO = "secondaryApiKeyRadio";
    private static final String GENERATE_API_KEY_BUTTON = "generateApiKeyButton";
    private static final String EYE_SLASH_REGULAR = "eye-slash-regular";
    private static final String EYE_REGULAR = "eye-regular";
    private static final String PASSWORD = "password";
    private static final String TEXT = "text";
    private static final String OUTPUT_SOCKET_GENERATE_KEY = "generateKey";
    private static final String COPY_TO_CLIPBOARD_JS_TEMPLATE = "navigator.clipboard.writeText('%s');";
    private static final String EASY_API_KEY_CLIENT_BUTTON_VIEW_TOGGLE_TOOLTIP_SHOW = "easy.api.key.client.button.view.toggle.tooltip.show";
    private static final String EASY_API_KEY_CLIENT_BUTTON_VIEW_TOGGLE_TOOLTIP_HIDE = "easy.api.key.client.button.view.toggle.tooltip.hide";
    private static final String EASY_API_KEY_CLIENT_EXPIRY_NEVER = "easy.api.key.client.expiry.never";
    private static final String EASY_API_KEY_CLIENT_EXPIRY_EXPIRED = "easy.api.key.client.expiry.expired";
    private static final String EASY_VIEW_API_KEYS_WIDGET_TITLE = "easy.view.api.keys.widget.title";
    private static final String EASY_API_KEY_CLIENT_MESSAGE_COPY = "easy.api.key.client.message.copy";
    private static final String EASY_API_KEY_GENERATE_BUTTON_LABEL = "easy.api.key.generate.button.label";
    private static final String EASY_API_KEY_REGENERATE_BUTTON_LABEL = "easy.api.key.regenerate.button.label";

    @Wire
    private Textbox primaryKey;

    @Wire
    private Textbox secondaryKey;

    @Wire
    private Label primaryApiKeyExpiryDateLabel;

    @Wire
    private Label secondaryApiKeyExpiryDateLabel;

    @Wire
    private Button primaryKeyToggleViewButton;

    @Wire
    private Button secondaryKeyToggleViewButton;

    @Wire
    private Button generateApiKeyButton;

    @Wire
    private Div primaryKeyContainer;

    @Wire
    private Div secondaryKeyContainer;

    @Wire
    private Div keyNotAvailable;

    @WireVariable
    private transient EasyApiKeyService easyApiKeyService;

    private transient EasyRestApiClientModel client;

    @WireVariable
    private transient NotificationService notificationService;

    @SocketEvent(socketId = SOCKET_SHOW_API_KEYS)
    public void load(EasyRestApiClientModel client) {
        this.setWidgetTitle(this.getLabel(EASY_VIEW_API_KEYS_WIDGET_TITLE));
        this.client = client;
        this.prepareViewComponents();
    }

    private void prepareViewComponents() {
        this.preparePrimaryKeyComponents();
        this.prepareSecondaryKeyComponents();
    }

    private void preparePrimaryKeyComponents() {
        if (StringUtils.isEmpty(this.client.getPrimaryKey())) {
            this.keyNotAvailable.setVisible(true);
            this.primaryKeyContainer.setVisible(false);
        } else {
            this.keyNotAvailable.setVisible(false);
            this.primaryKey.setValue(client.getPrimaryKey());
        }

        if (null == this.client.getPrimaryKeyExpiry()) {
            this.primaryApiKeyExpiryDateLabel.setValue(this.getApiKeyNeverExpireLabel());
        } else if (this.client.getPrimaryKeyExpiry().before(new Date())) {
            this.primaryApiKeyExpiryDateLabel.setValue(this.getApiKeyExpiredLabel());
        } else {
            this.primaryApiKeyExpiryDateLabel.setValue(this.client.getPrimaryKeyExpiry().toString());
        }

        this.setGenerateButtonLabel();
    }

    private void setGenerateButtonLabel() {
        if (this.primaryKeyContainer.isVisible()) {
            if (StringUtils.isEmpty(this.client.getPrimaryKey()) ||
                    (null != this.client.getPrimaryKeyExpiry() && this.client.getPrimaryKeyExpiry().before(new Date()))) {
                this.generateApiKeyButton.setLabel(this.getLabel(EASY_API_KEY_GENERATE_BUTTON_LABEL));
            } else {
                this.generateApiKeyButton.setLabel(this.getLabel(EASY_API_KEY_REGENERATE_BUTTON_LABEL));
            }
        } else {
            if (StringUtils.isEmpty(this.client.getSecondaryKey()) ||
                    (null != this.client.getSecondaryKeyExpiry() && this.client.getSecondaryKeyExpiry().before(new Date()))) {
                this.generateApiKeyButton.setLabel(this.getLabel(EASY_API_KEY_GENERATE_BUTTON_LABEL));
            } else {
                this.generateApiKeyButton.setLabel(this.getLabel(EASY_API_KEY_REGENERATE_BUTTON_LABEL));
            }
        }
    }

    private String getApiKeyNeverExpireLabel() {
        return this.getLabel(EASY_API_KEY_CLIENT_EXPIRY_NEVER);
    }

    private String getApiKeyExpiredLabel() {
        return this.getLabel(EASY_API_KEY_CLIENT_EXPIRY_EXPIRED);
    }

    private String getHideToolTipLabel() {
        return this.getLabel(EASY_API_KEY_CLIENT_BUTTON_VIEW_TOGGLE_TOOLTIP_HIDE);
    }

    private String getShowToolTipLabel() {
        return this.getLabel(EASY_API_KEY_CLIENT_BUTTON_VIEW_TOGGLE_TOOLTIP_SHOW);
    }

    private void prepareSecondaryKeyComponents() {
        if (StringUtils.isNotEmpty(this.client.getSecondaryKey())) {
            this.secondaryKey.setValue(this.client.getSecondaryKey());
        }

        if (null == this.client.getSecondaryKeyExpiry()) {
            this.secondaryApiKeyExpiryDateLabel.setValue(this.getApiKeyNeverExpireLabel());
        } else if (this.client.getSecondaryKeyExpiry().before(new Date())) {
            this.secondaryApiKeyExpiryDateLabel.setValue(this.getApiKeyExpiredLabel());
        } else {
            this.secondaryApiKeyExpiryDateLabel.setValue(this.client.getSecondaryKeyExpiry().toString());
        }
    }

    @ViewEvent(componentID = PRIMARY_KEY_VIEW_TOGGLE_BUTTON, eventName = Events.ON_CLICK)
    public void togglePrimaryKeyView() {
        if (Strings.CS.equals(this.primaryKey.getType(), TEXT)) {
            this.primaryKey.setType(PASSWORD);
            this.primaryKeyToggleViewButton.setImage(StringUtils.replace(this.primaryKeyToggleViewButton.getImage(), EYE_SLASH_REGULAR, EYE_REGULAR));
            this.primaryKeyToggleViewButton.setTooltip(this.getHideToolTipLabel());
        } else {
            this.primaryKey.setType(TEXT);
            this.primaryKeyToggleViewButton.setImage(StringUtils.replace(this.primaryKeyToggleViewButton.getImage(), EYE_REGULAR, EYE_SLASH_REGULAR));
            this.primaryKeyToggleViewButton.setTooltip(this.getShowToolTipLabel());
        }
    }

    @ViewEvent(componentID = SECONDARY_KEY_VIEW_TOGGLE_BUTTON, eventName = Events.ON_CLICK)
    public void toggleSecondaryKeyView() {
        if (Strings.CS.equals(this.secondaryKey.getType(), TEXT)) {
            this.secondaryKey.setType(PASSWORD);
            this.secondaryKeyToggleViewButton.setImage(StringUtils.replace(this.secondaryKeyToggleViewButton.getImage(), EYE_SLASH_REGULAR, EYE_REGULAR));
            this.secondaryKeyToggleViewButton.setTooltip(this.getHideToolTipLabel());
        } else {
            this.secondaryKey.setType(TEXT);
            this.secondaryKeyToggleViewButton.setImage(StringUtils.replace(this.secondaryKeyToggleViewButton.getImage(), EYE_REGULAR, EYE_SLASH_REGULAR));
            this.secondaryKeyToggleViewButton.setTooltip(this.getShowToolTipLabel());
        }
    }

    @ViewEvent(componentID = PRIMARY_KEY_COPY_BUTTON, eventName = Events.ON_CLICK)
    public void copyPrimaryKeyToClipboard() {
        this.executeCopy(this.primaryKey.getValue());
    }

    @ViewEvent(componentID = SECONDARY_KEY_COPY_BUTTON, eventName = Events.ON_CLICK)
    public void copySecondaryKeyToClipboard() {
        this.executeCopy(this.secondaryKey.getValue());
    }

    @ViewEvent(componentID = PRIMARY_KEY_RADIO, eventName = Events.ON_CHECK)
    public void showPrimaryKey() {
        this.secondaryKeyContainer.setVisible(false);
        if (StringUtils.isEmpty(this.client.getPrimaryKey())) {
            this.keyNotAvailable.setVisible(true);
        } else {
            this.keyNotAvailable.setVisible(false);
            this.primaryKeyContainer.setVisible(true);
            this.secondaryKey.setType(PASSWORD);
            this.secondaryKeyToggleViewButton.setImage(StringUtils.replace(this.secondaryKeyToggleViewButton.getImage(), EYE_SLASH_REGULAR, EYE_REGULAR));
        }
        this.setGenerateButtonLabel();
    }

    @ViewEvent(componentID = SECONDARY_KEY_RADIO, eventName = Events.ON_CHECK)
    public void showSecondaryKey() {
        this.primaryKeyContainer.setVisible(false);
        if (StringUtils.isEmpty(this.client.getSecondaryKey())) {
            this.keyNotAvailable.setVisible(true);
        } else {
            this.keyNotAvailable.setVisible(false);
            this.secondaryKeyContainer.setVisible(true);
            this.primaryKey.setType(PASSWORD);
            this.primaryKeyToggleViewButton.setImage(StringUtils.replace(this.primaryKeyToggleViewButton.getImage(), EYE_SLASH_REGULAR, EYE_REGULAR));
        }
        this.setGenerateButtonLabel();
    }


    @ViewEvent(componentID = GENERATE_API_KEY_BUTTON, eventName = Events.ON_CLICK)
    public void generateApiKey() {
        this.sendOutput(OUTPUT_SOCKET_GENERATE_KEY, this.client);
    }


    private void executeCopy(String value) {
        String copyToClipboardScript = String.format(COPY_TO_CLIPBOARD_JS_TEMPLATE, value);
        Clients.evalJavaScript(copyToClipboardScript);
        this.notificationService
                .notifyUser(StringUtils.EMPTY, "JustMessage", NotificationEvent.Level.SUCCESS,
                        this.getLabel(EASY_API_KEY_CLIENT_MESSAGE_COPY));
    }
}
