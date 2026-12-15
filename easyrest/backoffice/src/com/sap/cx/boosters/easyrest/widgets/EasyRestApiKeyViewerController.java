/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.widgets;

import com.hybris.cockpitng.annotations.SocketEvent;
import com.hybris.cockpitng.annotations.ViewEvent;
import com.hybris.cockpitng.util.DefaultWidgetController;
import com.sap.cx.boosters.easyrest.model.EasyRestApiClientModel;
import org.apache.commons.lang3.StringUtils;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.select.annotation.Wire;
import org.zkoss.zk.ui.select.annotation.WireVariable;
import org.zkoss.zul.Button;
import org.zkoss.zul.Div;
import org.zkoss.zul.Label;

import java.util.Date;

public class EasyRestApiKeyViewerController extends DefaultWidgetController {

    private static final String SOCKET_SHOW_API_KEYS = "showApiKeys";
    private static final String PRIMARY_KEY_RADIO = "primaryApiKeyRadio";
    private static final String SECONDARY_KEY_RADIO = "secondaryApiKeyRadio";
    private static final String GENERATE_API_KEY_BUTTON = "generateApiKeyButton";
    private static final String OUTPUT_SOCKET_GENERATE_KEY = "generateKey";
    private static final String EASY_VIEW_API_KEYS_WIDGET_TITLE = "easy.view.api.keys.widget.title";
    private static final String EASY_API_KEY_CLIENT_EXPIRY_NEVER = "easy.api.key.client.expiry.never";
    private static final String EASY_API_KEY_CLIENT_EXPIRY_EXPIRED = "easy.api.key.client.expiry.expired";
    private static final String EASY_API_KEY_GENERATE_BUTTON_LABEL = "easy.api.key.generate.button.label";
    private static final String EASY_API_KEY_REGENERATE_BUTTON_LABEL = "easy.api.key.regenerate.button.label";
    // Shown in place of the key value — the plaintext is never stored and cannot be retrieved.
    private static final String EASY_API_KEY_NOT_RETRIEVABLE = "easy.api.key.not.retrievable";

    @Wire
    private Label primaryKeyStatusLabel;

    @Wire
    private Label secondaryKeyStatusLabel;

    @Wire
    private Label primaryApiKeyExpiryDateLabel;

    @Wire
    private Label secondaryApiKeyExpiryDateLabel;

    @Wire
    private Button generateApiKeyButton;

    @Wire
    private Div primaryKeyContainer;

    @Wire
    private Div secondaryKeyContainer;

    @Wire
    private Div keyNotAvailable;

    private transient EasyRestApiClientModel client;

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
            this.primaryKeyContainer.setVisible(true);
            // The stored value is a hash — show a placeholder, not the hash itself.
            this.primaryKeyStatusLabel.setValue(this.getLabel(EASY_API_KEY_NOT_RETRIEVABLE));
        }

        if (null == this.client.getPrimaryKeyExpiry()) {
            this.primaryApiKeyExpiryDateLabel.setValue(this.getLabel(EASY_API_KEY_CLIENT_EXPIRY_NEVER));
        } else if (this.client.getPrimaryKeyExpiry().before(new Date())) {
            this.primaryApiKeyExpiryDateLabel.setValue(this.getLabel(EASY_API_KEY_CLIENT_EXPIRY_EXPIRED));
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

    private void prepareSecondaryKeyComponents() {
        if (StringUtils.isNotEmpty(this.client.getSecondaryKey())) {
            this.secondaryKeyContainer.setVisible(true);
            this.secondaryKeyStatusLabel.setValue(this.getLabel(EASY_API_KEY_NOT_RETRIEVABLE));
        }

        if (null == this.client.getSecondaryKeyExpiry()) {
            this.secondaryApiKeyExpiryDateLabel.setValue(this.getLabel(EASY_API_KEY_CLIENT_EXPIRY_NEVER));
        } else if (this.client.getSecondaryKeyExpiry().before(new Date())) {
            this.secondaryApiKeyExpiryDateLabel.setValue(this.getLabel(EASY_API_KEY_CLIENT_EXPIRY_EXPIRED));
        } else {
            this.secondaryApiKeyExpiryDateLabel.setValue(this.client.getSecondaryKeyExpiry().toString());
        }
    }

    @ViewEvent(componentID = PRIMARY_KEY_RADIO, eventName = Events.ON_CHECK)
    public void showPrimaryKey() {
        this.secondaryKeyContainer.setVisible(false);
        if (StringUtils.isEmpty(this.client.getPrimaryKey())) {
            this.keyNotAvailable.setVisible(true);
            this.primaryKeyContainer.setVisible(false);
        } else {
            this.keyNotAvailable.setVisible(false);
            this.primaryKeyContainer.setVisible(true);
        }
        this.setGenerateButtonLabel();
    }

    @ViewEvent(componentID = SECONDARY_KEY_RADIO, eventName = Events.ON_CHECK)
    public void showSecondaryKey() {
        this.primaryKeyContainer.setVisible(false);
        if (StringUtils.isEmpty(this.client.getSecondaryKey())) {
            this.keyNotAvailable.setVisible(true);
            this.secondaryKeyContainer.setVisible(false);
        } else {
            this.keyNotAvailable.setVisible(false);
            this.secondaryKeyContainer.setVisible(true);
        }
        this.setGenerateButtonLabel();
    }

    @ViewEvent(componentID = GENERATE_API_KEY_BUTTON, eventName = Events.ON_CLICK)
    public void generateApiKey() {
        this.sendOutput(OUTPUT_SOCKET_GENERATE_KEY, this.client);
    }
}
