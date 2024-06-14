/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.installer.EasyInstallerWizardService;
import com.sap.cx.boosters.easy.core.data.EasyInstallerWizardData;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

public class DefaultEasyInstallerWizardService implements EasyInstallerWizardService {

    private static final String EASY_INSTALLER_WIZARD_JSON_FILENAME = "easy-installer-wizard.json";
    private EasyCoreHelper easyCoreHelper;

    public Map getConfigurationSchema(EasyExtensionModel extension) throws EasyCoreException {
        String extensionDirectory = easyCoreHelper.getInstallationDirectory(extension);
        String groovyResourcePath = extension.getGroovyMainPath().replace("groovy", "resources");

        Path pathToEasyInstallerWizard = Paths.get(extensionDirectory, groovyResourcePath, EASY_INSTALLER_WIZARD_JSON_FILENAME);
        File fileEasyInstallerWizard = pathToEasyInstallerWizard.toFile();
        if (!fileEasyInstallerWizard.isFile())
            return null;

        Map configurationSchema = null;

        try {
            EasyInstallerWizardData easyInstallerWizardData = parseFile(fileEasyInstallerWizard);
            configurationSchema = easyInstallerWizardData.getConfigurationSchema();
        } catch (IOException e) {
            throw new EasyCoreException("Error occurred while parsing " + EASY_INSTALLER_WIZARD_JSON_FILENAME + " for extension " + extension.getName(), e);
        }

        return configurationSchema;
    }

    private EasyInstallerWizardData parseFile(File fileEasyInstallerWizard) throws IOException {
        ObjectMapper objectMapper = new ObjectMapper();
        EasyInstallerWizardData easyInstallerWizardData = objectMapper.readValue(fileEasyInstallerWizard, EasyInstallerWizardData.class);
        return easyInstallerWizardData;
    }

    public void setEasyCoreHelper(EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }
}
