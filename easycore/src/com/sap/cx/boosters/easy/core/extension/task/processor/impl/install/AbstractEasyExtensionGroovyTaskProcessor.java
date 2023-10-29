/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import org.apache.commons.lang3.StringUtils;

import java.nio.file.Paths;
import java.util.Optional;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.DEFAULT_GROOVY_MAIN_SRC;

/**
 * The abstract implementation of groovy tasks to have common definition of src path retrieval
 */
public abstract class AbstractEasyExtensionGroovyTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    /**
     * Gets groovy src extension path.
     *
     * @param easyExtension the easy extension
     * @return the groovy src extension path
     */
    protected String getGroovySrcExtensionPath(EasyExtensionModel easyExtension, EasyEventTypeEnum eventType) {

        String groovySrcExtensionPath;

        if (eventType == EasyEventTypeEnum.REINSTALL_EXTENSION) {
            groovySrcExtensionPath = getEasyHelper().getInstallationDirectory(easyExtension);
        } else {
            groovySrcExtensionPath = getEasyHelper().getAvailableVersionDirectory(easyExtension);
        }

        final String gMainPath = Optional.ofNullable(easyExtension.getGroovyMainPath()).orElse(DEFAULT_GROOVY_MAIN_SRC);

        if (StringUtils.isNotBlank(gMainPath)) {
            groovySrcExtensionPath = Paths.get(groovySrcExtensionPath, gMainPath).toString();
        }

        return groovySrcExtensionPath;

    }

}
