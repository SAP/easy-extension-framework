/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * A page of the extensions of a repository.
 */
@Schema(name = "EasyExtensionList")
public record ExtensionListData(List<ExtensionData> extensions, PaginationData pagination) {
}
