/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi;

import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import de.hybris.platform.adminapi.annotation.AdminApiController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * The Admin API for the events that the actions start.
 */
@AdminApiController
@RequestMapping(path = AbstractEasyAdminApiController.BASE_PATH + "/events", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Easy Events", description = "The state and the logs of actions")
public class EasyEventAdminApiController extends AbstractEasyAdminApiController {

    @Resource
    private EasyLogger easyLogger;

    @Resource
    private EasyEventLogSecrets easyEventLogSecrets;

    /**
     * @return an event with its logs
     */
    @GetMapping("/{event}")
    @Operation(summary = "Show an event", description = "Its status is RUNNING until all nodes are done, then SUCCESS, WARNING or FAILED. Scope: easy_viewer or easy_admin")
    public EasyEventLogData getEvent(@PathVariable("event") final String event) {
        checkIdentifier("id of the event", event);
        return easyEventLogSecrets.hide(easyLogger.getLogsForEvent(event));
    }
}
