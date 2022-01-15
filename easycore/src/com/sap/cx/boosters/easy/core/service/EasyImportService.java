/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import java.io.File;

/**
 *
 */
public interface EasyImportService
{

	void importImpexFile(final File file, final boolean legacyMode);

}
