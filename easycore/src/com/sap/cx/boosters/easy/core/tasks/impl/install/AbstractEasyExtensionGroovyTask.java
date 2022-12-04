/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.tasks.impl.install;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.tasks.EasyExtensionTask;
import com.sap.cx.boosters.easy.core.tasks.impl.AbstractEasyExtensionTask;
import org.apache.commons.lang3.StringUtils;

import java.nio.file.Paths;

/**
 * The type Abstract easy extension groovy task.
 */
public abstract class AbstractEasyExtensionGroovyTask extends AbstractEasyExtensionTask {

    /**
     * Gets groovy src extension path.
     *
     * @param easyExtension the easy extension
     *
     * @return the groovy src extension path
     */
    protected String getGroovySrcExtensionPath(EasyExtension easyExtension) {
        String groovySrcExtensionPath = easyExtension.getPath();
        final String gMainPath = easyExtension.getGroovyMainPath();

        if (StringUtils.isNotBlank(gMainPath)) {
            groovySrcExtensionPath = Paths.get(groovySrcExtensionPath, gMainPath).toString();
        }

        return groovySrcExtensionPath;

    }
}
