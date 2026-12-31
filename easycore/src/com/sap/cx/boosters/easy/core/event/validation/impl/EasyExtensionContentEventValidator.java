/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.validation.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionContentChecker;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionContentValidator;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.nio.file.Path;
import java.util.List;

/**
 * Checks the files of an extension before its installation or its update. The files are still in the repository, the first task
 * of the installation copies them from there.
 */
public class EasyExtensionContentEventValidator extends AbstractEasyEventValidator implements EasyExtensionContentChecker {

    private List<EasyExtensionContentValidator> easyExtensionContentValidators = List.of();

    @Override
    protected void validateEvent(final EasyEventModel easyEvent) {
        // A reinstallation loads the installed files again, they were checked before
        if (easyEvent.getType() != EasyEventTypeEnum.INSTALL_EXTENSION) {
            return;
        }
        this.check(easyEvent.getExtension());
    }

    @Override
    public void check(final EasyExtensionModel extension) {
        final String resourcePath = AbstractEasyExtensionTaskProcessor.getResourcePath(extension);
        if (resourcePath != null) {
            final Path resourceDirectory = Path.of(easyCoreHelper.getRepositoryDirectory(extension), resourcePath);
            easyExtensionContentValidators.forEach(validator -> validator.validate(extension, resourceDirectory));
        }
    }

    public void setEasyExtensionContentValidators(final List<EasyExtensionContentValidator> easyExtensionContentValidators) {
        this.easyExtensionContentValidators = easyExtensionContentValidators;
    }

}
