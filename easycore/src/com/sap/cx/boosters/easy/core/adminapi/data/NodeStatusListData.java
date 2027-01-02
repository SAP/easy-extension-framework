/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * The state of an extension on all nodes of the cluster.
 */
@Schema(name = "EasyNodeStatusList")
public record NodeStatusListData(List<NodeStatusData> nodes) {
}
