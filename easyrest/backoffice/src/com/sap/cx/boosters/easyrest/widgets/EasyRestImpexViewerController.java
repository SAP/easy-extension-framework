/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.widgets;

import com.hybris.cockpitng.annotations.SocketEvent;
import com.hybris.cockpitng.annotations.ViewEvent;
import com.hybris.cockpitng.util.DefaultWidgetController;
import com.sap.cx.boosters.easyrest.util.impex.EasyRestImpexGenerator;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zul.Filedownload;
import org.zkoss.zul.Textbox;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;

public class EasyRestImpexViewerController extends DefaultWidgetController {

    private static final String SOCKET_SHOWMODAL = "showModal";
    private static final String BUTTON_DOWNLOAD = "easyRestImpexDownloadButton";
    private static final String FILENAME = "easyrest_definitions.impex";

    private Textbox impexTextbox;

    @SocketEvent(socketId = SOCKET_SHOWMODAL)
    public void loadMetadata(Collection selectedGroups) {
        if(selectedGroups != null){
            final EasyRestImpexGenerator generator = new EasyRestImpexGenerator();
            this.impexTextbox.setValue(generator.generateImpex(selectedGroups));
        }
    }

    @ViewEvent(componentID = BUTTON_DOWNLOAD, eventName = Events.ON_CLICK)
    public void downloadMetadata()
    {
        final byte[] fileContent = impexTextbox.getText().getBytes(StandardCharsets.UTF_8);
        final String fileFormat = "application/impex";
        InputStream stream = new ByteArrayInputStream(fileContent);
        Filedownload.save(stream, fileFormat, FILENAME);
    }
}
