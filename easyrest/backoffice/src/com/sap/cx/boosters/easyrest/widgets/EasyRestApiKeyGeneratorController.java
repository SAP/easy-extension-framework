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

/**
 * ZK backoffice widget controller for the API Key Generator widget.
 *
 * <p>Generates a new primary or secondary API key for a selected
 * {@link EasyRestApiClientModel}, hashes it via {@link EasyApiKeyService}, persists the
 * hash, and displays the plaintext key once — the only opportunity to copy it, since the
 * stored hash cannot be reversed.
 *
 * <p>The widget is loaded via the {@value #SOCKET_GENERATE_API_KEY} input socket, which
 * receives the client model from the surrounding backoffice view.
 */
@SuppressWarnings("removal")
public class EasyRestApiKeyGeneratorController extends DefaultWidgetController {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestApiKeyGeneratorController.class);

    private static final String SOCKET_GENERATE_API_KEY = "generateKey";
    private static final String LIST_BOX_EXPIRY_UNIT = "lstExpiryUnit";
    private static final String BUTTON_GENERATE_KEY = "btnGenerate";
    private static final String COPY_GENERATED_KEY_BUTTON = "copyGeneratedKeyButton";
    protected static final String CLIENT_DETAILS = "clientDetails";

    // Format string for the clipboard write call. The key is passed as a JSON string
    // literal produced by ObjectMapper so all control characters are properly escaped.
    private static final String COPY_TO_CLIPBOARD_JS = "navigator.clipboard.writeText(%s);";

    // ObjectMapper is thread-safe after construction; reuse a single instance.
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @WireVariable
    private transient EasyApiKeyService easyApiKeyService;

    @WireVariable
    private transient ModelService modelService;

    private transient EasyRestApiClientModel client;

    @Wire
    private Intbox txtExpiryValue;

    @Wire
    private Combobox lstExpiryUnit;

    @Wire
    private Radio primaryApiKeyRadio;

    @Wire
    private Radio secondaryApiKeyRadio;

    @Wire
    private Button btnGenerate;

    @Wire
    private Div generatedKeyContainer;

    @Wire
    private Textbox generatedKeyTextbox;

    /**
     * Receives the client model from the input socket and resets the widget to its initial
     * state so a stale key from a previous invocation is never shown.
     */
    @SocketEvent(socketId = SOCKET_GENERATE_API_KEY)
    public void load(EasyRestApiClientModel client) {
        this.setWidgetTitle(this.getLabel("easy.generate.api.key.widget.title"));
        this.client = client;
        this.primaryApiKeyRadio.setChecked(true);
        this.secondaryApiKeyRadio.setChecked(false);
        this.lstExpiryUnit.setSelectedIndex(0);
        this.generatedKeyContainer.setVisible(false);
        this.generatedKeyTextbox.setValue("");
    }

    /** Updates the expiry value input visibility when the expiry unit selection changes. */
    @ViewEvent(componentID = LIST_BOX_EXPIRY_UNIT, eventName = Events.ON_SELECT)
    public void onUnitSelection() {
        if (lstExpiryUnit.getSelectedIndex() == 0) {
            txtExpiryValue.setVisible(false);
        } else {
            txtExpiryValue.setVisible(true);
            txtExpiryValue.setValue(0);
        }
    }

    /**
     * Handles the Generate button click. Shows a confirmation dialog before generating a
     * key so the user acknowledges that the existing key will be invalidated.
     *
     * <p>On confirmation: generates a plaintext key, hashes it, sets it on the appropriate
     * slot (primary or secondary) of the client model, persists the model, then reveals the
     * plaintext key once. If persistence fails the key is not shown — the user must retry.
     */
    @ViewEvent(componentID = BUTTON_GENERATE_KEY, eventName = Events.ON_CLICK)
    public void generateApiKey() {
        // Clear any previously shown key before showing the confirmation dialog.
        this.generatedKeyContainer.setVisible(false);
        this.generatedKeyTextbox.setValue("");

        Messagebox.show(this.getLabel("easy.api.key.client.label.warning"), this.getLabel("easy.api.key.client.confirmation.title"),
                new Messagebox.Button[]{Messagebox.Button.YES, Messagebox.Button.CANCEL}, Messagebox.QUESTION, event -> {
                    if (event.getButton() == Messagebox.Button.YES) {
                        if (this.client == null) {
                            Clients.showNotification(this.getLabel("easy.api.key.client.no.client.selected"), Clients.NOTIFICATION_TYPE_ERROR, null, null, -1);
                            return;
                        }
                        Date expiry;
                        if (this.lstExpiryUnit.getSelectedItem() == null) {
                            Clients.showNotification(this.getLabel("easy.api.key.client.expiry.unit.required"), Clients.NOTIFICATION_TYPE_ERROR, null, null, -1);
                            return;
                        } else if (this.lstExpiryUnit.getSelectedIndex() == 0) {
                            expiry = null;
                        } else {
                            int expiryValue = Objects.requireNonNullElse(this.txtExpiryValue.getValue(), 0);
                            if (expiryValue <= 0) {
                                Clients.showNotification(this.getLabel("easy.api.key.client.expiry.value.constraint"), Clients.NOTIFICATION_TYPE_ERROR, null, null, -1);
                                return;
                            }
                            expiry = getCalendar().getTime();
                        }

                        String apiKey = this.easyApiKeyService.generateApiKey();
                        String hashedKey = this.easyApiKeyService.hashApiKey(apiKey);
                        if (this.primaryApiKeyRadio.isSelected()) {
                            this.client.setPrimaryKey(hashedKey);
                            this.client.setPrimaryKeyExpiry(expiry);
                        } else {
                            this.client.setSecondaryKey(hashedKey);
                            this.client.setSecondaryKeyExpiry(expiry);
                        }
                        try {
                            this.modelService.save(this.client);
                            this.modelService.refresh(this.client);
                        } catch (Exception e) {
                            LOG.error("Failed to persist API key for client [{}]: {}", this.client.getId(), e.getMessage());
                            Clients.showNotification(this.getLabel("easy.api.key.client.save.error"), Clients.NOTIFICATION_TYPE_ERROR, null, null, -1);
                            return;
                        }

                        // Reveal the plaintext key inline with a copy button.
                        // This is the only opportunity to copy it — the hash stored in the model
                        // cannot be reversed. The key is cleared when the widget reloads.
                        this.generatedKeyTextbox.setValue(apiKey);
                        this.generatedKeyContainer.setVisible(true);

                        this.sendOutput(CLIENT_DETAILS, this.client);
                    }
                });
    }

    /**
     * Copies the displayed plaintext key to the user's clipboard via a JavaScript call.
     * Uses {@link ObjectMapper#writeValueAsString} to produce a spec-compliant JSON string
     * literal that safely encodes all control characters (U+0000–U+001F).
     */
    @ViewEvent(componentID = COPY_GENERATED_KEY_BUTTON, eventName = Events.ON_CLICK)
    public void copyGeneratedKey() {
        String key = this.generatedKeyTextbox.getValue();
        if (key != null && !key.isBlank()) {
            try {
                String jsonKey = OBJECT_MAPPER.writeValueAsString(key);
                Clients.evalJavaScript(String.format(COPY_TO_CLIPBOARD_JS, jsonKey));
                Clients.showNotification(this.getLabel("easy.api.key.client.message.copy"), Clients.NOTIFICATION_TYPE_INFO, null, null, 3000);
            } catch (JsonProcessingException e) {
                // Unreachable for a plain String value, but required by the checked exception.
                LOG.warn("Failed to encode API key for clipboard: {}", e.getMessage());
            }
        }
    }

    /**
     * Computes a future expiry date by advancing the current time by the amount entered in
     * the expiry value field, using the unit selected in the expiry unit combo box.
     *
     * <p>Index mapping: 1 = days, 2 = weeks, 3 = months, 4 = years.
     * Index 0 (no expiry) is handled by the caller before this method is reached.
     *
     * @throws IllegalStateException if an unrecognised index is received — this indicates a
     *                               UI wiring error rather than user input, and must not
     *                               silently produce an immediately-expired key.
     */
    private Calendar getCalendar() {
        Calendar cal = Calendar.getInstance();
        int value = Objects.requireNonNullElse(this.txtExpiryValue.getValue(), 0);
        int index = this.lstExpiryUnit.getSelectedIndex();
        if (index == 1) {
            cal.add(Calendar.DAY_OF_YEAR, value);
        } else if (index == 2) {
            cal.add(Calendar.WEEK_OF_YEAR, value);
        } else if (index == 3) {
            cal.add(Calendar.MONTH, value);
        } else if (index == 4) {
            cal.add(Calendar.YEAR, value);
        } else {
            throw new IllegalStateException("Unrecognized expiry unit index: " + index);
        }
        return cal;
    }
}
