/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * The releases of a system repository.
 */
@Schema(name = "EasyReleaseList")
public record ReleaseListData(@Schema(description = "The releases, the highest name first. Empty if this is no system repository") List<String> releases) {
}
