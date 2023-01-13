package com.sap.cx.boosters.easy.core.helpers;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

import javax.validation.constraints.NotBlank;

public interface EasyExtensionHelper {
    String formatVersion(final EasyRepositoryModel repository, final String version);

    String getInstallationDirectory(EasyExtension easyExtension);

    String getAvailableVersionDirectory(EasyExtension easyExtension);

    String getRepositoryDirectory(EasyExtension easyExtension);

    String sanitize(@NotBlank String input);
}
