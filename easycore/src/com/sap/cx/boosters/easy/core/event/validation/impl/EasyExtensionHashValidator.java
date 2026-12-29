package com.sap.cx.boosters.easy.core.event.validation.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class EasyExtensionHashValidator extends EasyExtensionPrerequisitesValidator {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionHashValidator.class);

    @Override
    protected void validateEvent(final EasyEventModel easyEvent) {
        super.validateEvent(easyEvent);
        if (easyCoreHelper.isEasyExtensionCheckHashEnabled() && List.of(EasyEventTypeEnum.UNINSTALL_EXTENSION, EasyEventTypeEnum.REINSTALL_EXTENSION).contains(easyEvent.getType())) {
            LOG.debug("Validating easy extension installation prerequisites for event '{}'", easyEvent.getCode());
            final EasyExtensionModel extension = easyEvent.getExtension();
            if (extension.getRepository() instanceof EasyLocalRepositoryModel) {
                LOG.debug("Hash validation is not required for local repository");
            } else validateHashForExtension(easyEvent);
            LOG.debug("Validated easy extension installation prerequisites for event '{}'", easyEvent.getCode());
        }
    }

    private void validateHashForExtension(final EasyEventModel easyEvent) {
        final EasyExtensionModel extension = easyEvent.getExtension();
        final String extensionDirectoryPath = easyCoreHelper.getInstallationDirectory(easyEvent);
        if (!Path.of(extensionDirectoryPath).toFile().exists()) {
            throw new ValidationException("Easy extension '" + extension.getId() + "' is not found. Cannot proceed with action!");
        }
        final String calculatedInstalledVersionHash = easyCoreHelper.getHashForDirectory(extensionDirectoryPath);

        final Map<ExtensionVersionType, String> hash = extension.getHash();
        final String storedInstalledVersionHash = (hash == null) ? null : hash.get(ExtensionVersionType.INSTALLED);
        if (!Objects.equals(storedInstalledVersionHash, calculatedInstalledVersionHash)) {
            throw new ValidationException("Invalid extension state. It seems unauthorised modification has been done to the extension files at file system.");
        }
    }

}
