package com.sap.cx.boosters.easy.core.tasks.install;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.tasks.EasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.core.Registry;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;

public abstract class AbstractEasyExtensionGroovyTask implements EasyExtensionTask {

    protected String getGroovySrcExtensionPath(EasyExtension easyExtension) {
        String groovySrcExtensionPath = easyExtension.getPath();
        final String gMainPath = easyExtension.getGroovyMainPath();

        if (StringUtils.isNotBlank(gMainPath)) {
            groovySrcExtensionPath = Paths.get(groovySrcExtensionPath, gMainPath).toString();
        }

        return groovySrcExtensionPath;

    }
}
