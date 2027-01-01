/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The answer to an action that has been started.
 */
@Schema(name = "EasyStartedEvent", description = "An action that has been started. Its event shows when it is done, and how it ended")
public record StartedEventData(
        @Schema(description = "The id of the event, also in the address of the header Location") String eventId,
        @Schema(description = "RUNNING") String status) {
}
