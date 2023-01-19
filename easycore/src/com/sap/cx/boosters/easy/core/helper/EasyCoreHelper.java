package com.sap.cx.boosters.easy.core.helper;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

import javax.validation.constraints.NotBlank;
import java.io.File;
import java.util.List;

public interface EasyCoreHelper {
    String formatVersion(final String repositoryVersion, final String extensionVersion);

    String getInstallationDirectory(EasyExtension easyExtension);

    String getAvailableVersionDirectory(EasyExtension easyExtension);

    String getRepositoryDirectory(EasyExtension easyExtension);

    String getRepositoryBaseDirectory();

    boolean isEasyExtension(File easyExtensionDir);

    List<EasyExtension> parseEasyExtensions(EasyRepositoryModel repository) throws EasyCoreException;

    EasyExtension parseEasyExtension(File easyExtensionDir);

    String sanitize(@NotBlank String input);
}
