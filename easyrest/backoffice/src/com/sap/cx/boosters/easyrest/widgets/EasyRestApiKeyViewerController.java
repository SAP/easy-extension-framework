/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.widgets;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hybris.cockpitng.annotations.SocketEvent;
import com.hybris.cockpitng.annotations.ViewEvent;
import com.hybris.cockpitng.util.DefaultWidgetController;
import com.sap.cx.boosters.easyrest.model.EasyRestApiClientModel;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.select.annotation.Wire;
import org.zkoss.zk.ui.util.Clients;
import org.zkoss.zul.Button;
import org.zkoss.zul.Div;
import org.zkoss.zul.Label;
import org.zkoss.zul.Textbox;

import java.util.Date;

public class EasyRestApiKeyViewerController extends DefaultWidgetController {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestApiKeyViewerController.class);

    private static final String SOCKET_SHOW_API_KEYS = "showApiKeys";
    private static final String GENERATE_API_KEY_BUTTON = "generateApiKeyButton";
    private static final String COPY_CLIENT_ID_BUTTON = "copyClientIdButton";
    private static final String OUTPUT_SOCKET_GENERATE_KEY = "generateKey";
    private static final String COPY_TO_CLIPBOARD_JS = "navigator.clipboard.writeText(%s);";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Wire
    private Textbox clientIdTextbox;

    @Wire
    private Div noKeysContainer;

    @Wire
    private Div primaryKeyContainer;

    @Wire
    private Label primaryApiKeyExpiryDateLabel;

    @Wire
    private Div secondaryKeyContainer;

    @Wire
    private Label secondaryApiKeyExpiryDateLabel;

    @Wire
    private Button generateApiKeyButton;

    private transient EasyRestApiClientModel client;

    @SocketEvent(socketId = SOCKET_SHOW_API_KEYS)
    public void load(final EasyRestApiClientModel client) {
        this.setWidgetTitle(this.getLabel("easy.view.api.keys.widget.title"));
        this.client = client;
        this.clientIdTextbox.setValue(client.getId());
        refreshKeyDisplay();
    }

    @ViewEvent(componentID = GENERATE_API_KEY_BUTTON, eventName = Events.ON_CLICK)
    public void generateApiKey() {
        this.sendOutput(OUTPUT_SOCKET_GENERATE_KEY, this.client);
    }

    @ViewEvent(componentID = COPY_CLIENT_ID_BUTTON, eventName = Events.ON_CLICK)
    public void copyClientId() {
        copyToClipboard(this.clientIdTextbox.getValue());
    }

    private void refreshKeyDisplay() {
        final boolean hasPrimary = StringUtils.isNotEmpty(this.client.getPrimaryKey());
        final boolean hasSecondary = StringUtils.isNotEmpty(this.client.getSecondaryKey());
        final boolean hasAnyKey = hasPrimary || hasSecondary;

        this.noKeysContainer.setVisible(!hasAnyKey);
        this.primaryKeyContainer.setVisible(hasPrimary);
        this.secondaryKeyContainer.setVisible(hasSecondary);

        if (hasPrimary) {
            this.primaryApiKeyExpiryDateLabel.setValue(expiryLabel(this.client.getPrimaryKeyExpiry()));
        }
        if (hasSecondary) {
            this.secondaryApiKeyExpiryDateLabel.setValue(expiryLabel(this.client.getSecondaryKeyExpiry()));
        }

        final String buttonLabel = hasAnyKey
                ? this.getLabel("easy.api.key.rotate.button.label")
                : this.getLabel("easy.api.key.generate.button.label");
        this.generateApiKeyButton.setLabel(buttonLabel);
    }

    private String expiryLabel(final Date expiry) {
        if (expiry == null) {
            return this.getLabel("easy.api.key.client.expiry.never");
        }
        return expiry.before(new Date())
                ? this.getLabel("easy.api.key.client.expiry.expired")
                : expiry.toString();
    }

    private void copyToClipboard(final String value) {
        if (value != null && !value.isBlank()) {
            try {
                final String jsonValue = OBJECT_MAPPER.writeValueAsString(value);
                Clients.evalJavaScript(String.format(COPY_TO_CLIPBOARD_JS, jsonValue));
                Clients.showNotification(this.getLabel("easy.api.key.client.message.copy"), Clients.NOTIFICATION_TYPE_INFO, null, null, 3000);
            } catch (JsonProcessingException exception) {
                LOG.warn("Failed to encode value for clipboard: {}", exception.getMessage());
            }
        }
    }
}
