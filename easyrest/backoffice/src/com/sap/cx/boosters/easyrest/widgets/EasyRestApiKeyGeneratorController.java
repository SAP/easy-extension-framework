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
import com.sap.cx.boosters.easyrest.service.EasyApiKeyService;
import de.hybris.platform.servicelayer.model.ModelService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.select.annotation.Wire;
import org.zkoss.zk.ui.select.annotation.WireVariable;
import org.zkoss.zk.ui.util.Clients;
import org.zkoss.zul.*;

import java.util.Calendar;
import java.util.Date;
import java.util.Objects;

public class EasyRestApiKeyGeneratorController extends DefaultWidgetController {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestApiKeyGeneratorController.class);

    private static final String SOCKET_GENERATE_API_KEY = "generateKey";
    private static final String BUTTON_GENERATE_KEY = "btnGenerate";
    private static final String COPY_GENERATED_KEY_BUTTON = "copyGeneratedKeyButton";
    private static final String COPY_GENERATED_SECONDARY_KEY_BUTTON = "copyGeneratedSecondaryKeyButton";
    private static final String DONE_GENERATED_KEY_BUTTON = "doneGeneratedKeyButton";
    protected static final String CLIENT_DETAILS = "clientDetails";

    private static final String SLOT_VALUE_BOTH = "both";

    private static final String COPY_TO_CLIPBOARD_JS = "navigator.clipboard.writeText(%s);";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @WireVariable
    private transient EasyApiKeyService easyApiKeyService;

    @WireVariable
    private transient ModelService modelService;

    private transient EasyRestApiClientModel client;

    @Wire
    private Combobox lstKeySlot;

    @Wire
    private Intbox txtExpiryValue;

    @Wire
    private Combobox lstExpiryUnit;

    @Wire
    private Div generatedKeyContainer;

    @Wire
    private Div generateFormContainer;

    @Wire
    private Div generatedPrimaryKeyBlock;

    @Wire
    private Div generatedSecondaryKeyBlock;

    @Wire
    private Textbox generatedKeyTextbox;

    @Wire
    private Textbox generatedSecondaryKeyTextbox;

    @SocketEvent(socketId = SOCKET_GENERATE_API_KEY)
    public void load(final EasyRestApiClientModel client) {
        this.setWidgetTitle(this.getLabel("easy.generate.api.key.widget.title"));
        this.client = client;
        this.lstKeySlot.setSelectedIndex(0);
        this.lstExpiryUnit.setSelectedIndex(0);
        this.txtExpiryValue.setValue(90);
        this.generateFormContainer.setVisible(true);
        this.generatedKeyContainer.setVisible(false);
        this.generatedKeyTextbox.setValue("");
        this.generatedSecondaryKeyTextbox.setValue("");
        this.generatedSecondaryKeyBlock.setVisible(false);
    }

    @ViewEvent(componentID = BUTTON_GENERATE_KEY, eventName = Events.ON_CLICK)
    public void generateApiKey() {
        this.generatedKeyContainer.setVisible(false);
        this.generatedKeyTextbox.setValue("");
        this.generatedSecondaryKeyTextbox.setValue("");

        if (this.lstKeySlot.getSelectedItem() == null) {
            Clients.showNotification(this.getLabel("easy.api.key.client.slot.required"), Clients.NOTIFICATION_TYPE_ERROR, null, null, -1);
            return;
        }
        if (this.lstExpiryUnit.getSelectedItem() == null) {
            Clients.showNotification(this.getLabel("easy.api.key.client.expiry.unit.required"), Clients.NOTIFICATION_TYPE_ERROR, null, null, -1);
            return;
        }
        final int expiryValue = Objects.requireNonNullElse(this.txtExpiryValue.getValue(), 0);
        if (expiryValue <= 0) {
            Clients.showNotification(this.getLabel("easy.api.key.client.expiry.value.constraint"), Clients.NOTIFICATION_TYPE_ERROR, null, null, -1);
            return;
        }

        Messagebox.show(this.getLabel("easy.api.key.client.label.warning"), this.getLabel("easy.api.key.client.confirmation.title"),
                new Messagebox.Button[]{Messagebox.Button.YES, Messagebox.Button.CANCEL}, Messagebox.QUESTION, event -> {
                    if (event.getButton() == Messagebox.Button.YES) {
                        if (this.client == null) {
                            Clients.showNotification(this.getLabel("easy.api.key.client.no.client.selected"), Clients.NOTIFICATION_TYPE_ERROR, null, null, -1);
                            return;
                        }
                        final Date expiry = computeExpiry();
                        final String slotValue = (String) this.lstKeySlot.getSelectedItem().getValue();
                        final boolean generateBoth = SLOT_VALUE_BOTH.equals(slotValue);
                        final boolean isPrimary = "primary".equals(slotValue) || generateBoth;
                        final boolean isSecondary = "secondary".equals(slotValue) || generateBoth;

                        String primaryApiKey = null;
                        String secondaryApiKey = null;

                        if (isPrimary) {
                            primaryApiKey = this.easyApiKeyService.generateApiKey(this.client.getId());
                            this.client.setPrimaryKey(this.easyApiKeyService.hashApiKey(primaryApiKey));
                            this.client.setPrimaryKeyExpiry(expiry);
                        }
                        if (isSecondary) {
                            secondaryApiKey = this.easyApiKeyService.generateApiKey(this.client.getId());
                            this.client.setSecondaryKey(this.easyApiKeyService.hashApiKey(secondaryApiKey));
                            this.client.setSecondaryKeyExpiry(expiry);
                        }

                        try {
                            this.modelService.save(this.client);
                            this.modelService.refresh(this.client);
                        } catch (Exception exception) {
                            LOG.error("Failed to persist API key for client [{}]: {}", this.client.getId(), exception.getMessage());
                            Clients.showNotification(this.getLabel("easy.api.key.client.save.error"), Clients.NOTIFICATION_TYPE_ERROR, null, null, -1);
                            return;
                        }

                        this.generateFormContainer.setVisible(false);

                        // primary block is always shown; label is relevant only when both are shown
                        this.generatedPrimaryKeyBlock.setVisible(isPrimary);
                        this.generatedKeyTextbox.setValue(isPrimary ? primaryApiKey : "");

                        this.generatedSecondaryKeyBlock.setVisible(isSecondary);
                        this.generatedSecondaryKeyTextbox.setValue(isSecondary ? secondaryApiKey : "");

                        this.generatedKeyContainer.setVisible(true);
                    }
                });
    }

    @ViewEvent(componentID = COPY_GENERATED_KEY_BUTTON, eventName = Events.ON_CLICK)
    public void copyGeneratedKey() {
        copyToClipboard(this.generatedKeyTextbox.getValue());
    }

    @ViewEvent(componentID = COPY_GENERATED_SECONDARY_KEY_BUTTON, eventName = Events.ON_CLICK)
    public void copyGeneratedSecondaryKey() {
        copyToClipboard(this.generatedSecondaryKeyTextbox.getValue());
    }

    @ViewEvent(componentID = DONE_GENERATED_KEY_BUTTON, eventName = Events.ON_CLICK)
    public void doneGeneratedKey() {
        this.generatedKeyTextbox.setValue("");
        this.generatedSecondaryKeyTextbox.setValue("");
        this.generatedSecondaryKeyBlock.setVisible(false);
        this.generatedKeyContainer.setVisible(false);
        this.generateFormContainer.setVisible(true);
        this.sendOutput(CLIENT_DETAILS, this.client);
    }

    private void copyToClipboard(final String value) {
        if (value != null && !value.isBlank()) {
            try {
                final String jsonKey = OBJECT_MAPPER.writeValueAsString(value);
                Clients.evalJavaScript(String.format(COPY_TO_CLIPBOARD_JS, jsonKey));
                Clients.showNotification(this.getLabel("easy.api.key.client.message.copy"), Clients.NOTIFICATION_TYPE_INFO, null, null, 3000);
            } catch (JsonProcessingException exception) {
                LOG.warn("Failed to encode API key for clipboard: {}", exception.getMessage());
            }
        }
    }

    private Date computeExpiry() {
        final Calendar cal = Calendar.getInstance();
        final int value = Objects.requireNonNullElse(this.txtExpiryValue.getValue(), 0);
        final int index = this.lstExpiryUnit.getSelectedIndex();
        if (index == 0) {
            cal.add(Calendar.DAY_OF_YEAR, value);
        } else if (index == 1) {
            cal.add(Calendar.WEEK_OF_YEAR, value);
        } else if (index == 2) {
            cal.add(Calendar.MONTH, value);
        } else if (index == 3) {
            cal.add(Calendar.YEAR, value);
        } else {
            throw new IllegalStateException("Unrecognized expiry unit index: " + index);
        }
        return cal.getTime();
    }
}
