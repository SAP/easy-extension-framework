/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.install;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import org.apache.commons.lang3.StringUtils;

import java.nio.file.Paths;

/**
 * The abstract implementation of groovy tasks to have common definition of src path retrieval
 */
public abstract class AbstractEasyExtensionGroovyTask extends AbstractEasyExtensionTask {

    /**
     * Gets groovy src extension path.
     *
     * @param easyExtension the easy extension
     *
     * @return the groovy src extension path
     */
    protected String getGroovySrcExtensionPath(EasyExtension easyExtension, boolean installed) {
        String groovySrcExtensionPath;
        if(installed) {
            groovySrcExtensionPath = easyCoreHelper.getInstallationDirectory(easyExtension);
        }else {
            groovySrcExtensionPath = easyCoreHelper.getAvailableVersionDirectory(easyExtension);
        }
        final String gMainPath = easyExtension.getGroovyMainPath();

        if (StringUtils.isNotBlank(gMainPath)) {
            groovySrcExtensionPath = Paths.get(groovySrcExtensionPath, gMainPath).toString();
        }

        return groovySrcExtensionPath;

    }
}
