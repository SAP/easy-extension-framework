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
import de.hybris.platform.servicelayer.model.ModelService;
import org.zkoss.lang.Strings;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.select.annotation.Wire;
import org.zkoss.zk.ui.select.annotation.WireVariable;
import org.zkoss.zk.ui.util.Clients;
import org.zkoss.zul.*;

import java.util.Calendar;
import java.util.Date;

@SuppressWarnings("removal")
public class EasyRestApiKeyGeneratorController extends DefaultWidgetController {

    private static final String SOCKET_GENERATE_API_KEY = "generateKey";

    private static final String LIST_BOX_EXPIRY_UNIT = "lstExpiryUnit";

    private static final String BUTTON_GENERATE_KEY = "btnGenerate";

    protected static final String CLIENT_DETAILS = "clientDetails";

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

    @WireVariable
    private transient NotificationService notificationService;

    @SocketEvent(socketId = SOCKET_GENERATE_API_KEY)
    public void load(EasyRestApiClientModel client) {
        this.setWidgetTitle(this.getLabel("easy.generate.api.key.widget.title"));
        this.client = client;
        this.primaryApiKeyRadio.setChecked(true);
        this.secondaryApiKeyRadio.setChecked(false);
        this.lstExpiryUnit.setSelectedIndex(0);
    }

    @ViewEvent(componentID = LIST_BOX_EXPIRY_UNIT, eventName = Events.ON_SELECT)
    public void onUnitSelection() {
        if (lstExpiryUnit.getSelectedIndex() == 0) {
            txtExpiryValue.setVisible(false);
        } else {
            txtExpiryValue.setVisible(true);
            txtExpiryValue.setValue(0);
        }
    }

    @ViewEvent(componentID = BUTTON_GENERATE_KEY, eventName = Events.ON_CLICK)
    public void generateApiKey() {
        Messagebox.show(this.getLabel("easy.api.key.client.label.warning"), this.getLabel("easy.api.key.client.confirmation.title"), new Messagebox.Button[]
                {Messagebox.Button.YES, Messagebox.Button.CANCEL}, Messagebox.QUESTION, event -> {
            if (event.getButton() == Messagebox.Button.YES) {
                Date expiry;
                if (this.lstExpiryUnit.getSelectedItem() == null) {
                    Clients.showNotification("An expiry unit must be selected!", Clients.NOTIFICATION_TYPE_ERROR, null, null, -1);
                    return;
                } else if (this.lstExpiryUnit.getSelectedIndex() == 0) {
                    expiry = null;
                } else {
                    int expiryValue = this.txtExpiryValue.getValue();
                    if (expiryValue <= 0) {
                        Clients.showNotification(this.getLabel("easy.api.key.client.expiry.value.constraint"), Clients.NOTIFICATION_TYPE_ERROR, null, null, -1);
                        return;
                    }
                    expiry = getCalendar().getTime();
                }
                String apiKey = this.easyApiKeyService.generateApiKey(this.client);
                if (this.primaryApiKeyRadio.isSelected()) {
                    this.client.setPrimaryKey(apiKey);
                    this.client.setPrimaryKeyExpiry(expiry);
                } else {
                    this.client.setSecondaryKey(apiKey);
                    this.client.setSecondaryKeyExpiry(expiry);
                }
                this.modelService.save(this.client);
                this.modelService.refresh(this.client);
                this.notificationService
                        .notifyUser(Strings.EMPTY, "JustMessage", NotificationEvent.Level.SUCCESS,
                                this.getLabel("easy.api.key.generate.success"));
                this.sendOutput(CLIENT_DETAILS, this.client);
            }
        });

    }

    private Calendar getCalendar() {
        Calendar cal = Calendar.getInstance();
        if (this.lstExpiryUnit.getSelectedIndex() == 1) {
            cal.add(Calendar.DAY_OF_YEAR, this.txtExpiryValue.getValue());
        } else if (this.lstExpiryUnit.getSelectedIndex() == 2) {
            cal.add(Calendar.WEEK_OF_YEAR, this.txtExpiryValue.getValue());
        } else if (this.lstExpiryUnit.getSelectedIndex() == 3) {
            cal.add(Calendar.MONTH, this.txtExpiryValue.getValue());
        } else {
            cal.add(Calendar.YEAR, this.txtExpiryValue.getValue());
        }
        return cal;
    }

}
