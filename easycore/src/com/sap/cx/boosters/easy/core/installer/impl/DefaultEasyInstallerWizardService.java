/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.data.EasyInstallerWizardData;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.installer.EasyInstallerWizardService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Map;

public class DefaultEasyInstallerWizardService implements EasyInstallerWizardService {

    private static final String EASY_INSTALLER_WIZARD_JSON_FILENAME = "easy-installer-wizard.json";
    private EasyCoreHelper easyCoreHelper;

    public Map<String, Object> getConfigurationSchema(final EasyExtensionModel extension) throws EasyCoreException {
        final String extensionDirectory = easyCoreHelper.getRepositoryDirectory(extension);
        final String rawGroovyPath = extension.getGroovyMainPath();
        final String groovyResourcePath;
        if (rawGroovyPath == null) {
            groovyResourcePath = "resources";
        } else {
            final Path groovyPath = Path.of(rawGroovyPath);
            final Path parent = groovyPath.getParent();
            groovyResourcePath = parent == null ? "resources" : parent.resolve("resources").toString();
        }

        final Path pathToEasyInstallerWizard = Paths.get(extensionDirectory, groovyResourcePath, EASY_INSTALLER_WIZARD_JSON_FILENAME);
        final File fileEasyInstallerWizard = pathToEasyInstallerWizard.toFile();
        if (!fileEasyInstallerWizard.isFile())
            return Collections.emptyMap();

        Map<String, Object> configurationSchema;

        try {
            final EasyInstallerWizardData easyInstallerWizardData = parseFile(fileEasyInstallerWizard);
            configurationSchema = easyInstallerWizardData.getConfigurationSchema();
        } catch (final IOException exception) {
            throw new EasyCoreException("Error occurred while parsing " + EASY_INSTALLER_WIZARD_JSON_FILENAME + " for extension " + extension.getName(), exception);
        }

        return configurationSchema;
    }

    private EasyInstallerWizardData parseFile(final File fileEasyInstallerWizard) throws IOException {
        return new ObjectMapper().readValue(fileEasyInstallerWizard, EasyInstallerWizardData.class);
    }

    public void setEasyCoreHelper(final EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }
}
