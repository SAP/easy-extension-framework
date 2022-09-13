/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.widgets;

import com.hybris.cockpitng.annotations.SocketEvent;
import com.hybris.cockpitng.util.DefaultWidgetController;
import com.sap.cx.boosters.easyrest.util.impex.EasyRestImpexGenerator;
import org.zkoss.zul.Textbox;

import java.util.Collection;

public class EasyRestMetadataViewerController extends DefaultWidgetController {

    private static final String SOCKET_SHOWMODAL = "showModal";

    private Textbox impexTextbox;

    @SocketEvent(socketId = SOCKET_SHOWMODAL)
    public void loadMetadata(Collection selectedGroups) {
        if(selectedGroups != null){
            final EasyRestImpexGenerator generator = new EasyRestImpexGenerator();
            this.impexTextbox.setValue(generator.generateImpex(selectedGroups));
        }
    }
}
