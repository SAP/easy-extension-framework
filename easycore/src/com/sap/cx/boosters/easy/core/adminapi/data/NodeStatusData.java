/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The state of an extension on one node of the cluster.
 */
@Schema(name = "EasyNodeStatus", description = "The state of an extension on one node of the cluster")
public record NodeStatusData(
        String nodeId,
        @Schema(description = "The group of the node") String nodeType,
        String nodeName,
        @Schema(description = "The state of the last event of the extension on this node") String status) {

    /**
     * @param status the state of the last event on a node
     * @return what the API shows of it
     */
    public static NodeStatusData of(final EasyLocalEventLogData status) {
        return new NodeStatusData(status.getNodeId(), status.getNodeType(), status.getNodeName(), status.getStatus());
    }
}
