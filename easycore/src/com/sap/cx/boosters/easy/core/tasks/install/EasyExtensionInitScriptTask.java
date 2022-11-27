package com.sap.cx.boosters.easy.core.tasks.install;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.tasks.EasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import de.hybris.bootstrap.config.BootstrapConfigException;
import de.hybris.platform.core.Registry;
import de.hybris.platform.util.Config;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Properties;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_PROPERTIES_FILENAME;

public class EasyExtensionInitScriptTask implements EasyExtensionTask {
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionInitScriptTask.class);

    @Override
    public void perform(EasyExtension easyExtension, EasyExtensionReloadParameters parameters) {
        if (parameters.shouldInitScript()) {
            final String initRelativeFilePath = easyExtension.getInit();
            if (StringUtils.isEmpty(initRelativeFilePath)) {
                return;
            }

            final var initFile = new File(easyExtension.getGroovySrcExtensionPath() + File.separator + initRelativeFilePath);
            if (!initFile.exists()) {
                LOG.error("Init Easy Extension {} failed. File '{}' is missing.", easyExtension.getName(), initRelativeFilePath);
                return;
            }


            LOG.info("Initializing Easy Extension {} ...", easyExtension.getName());
            final var start = Instant.now();

            try {
                var engine = new GroovyScriptEngine(easyExtension.getGroovySrcExtensionPath());

                final var binding = new Binding();
                binding.setVariable("spring", Registry.getApplicationContext());

                engine.run(initRelativeFilePath, binding);

                final var end = Instant.now();
                final var timeElapsed = Duration.between(start, end);
                LOG.info("Easy Extension {} initialized in {} ms", easyExtension.getName(), timeElapsed.toMillis());
            } catch (final Exception e) {
                LOG.error("Init Easy Extension {}", easyExtension.getName(), e);
            }
        } else {
            LOG.debug("Reload parameters disabled init script for easy extension : {}", easyExtension.getId());
        }
    }
}
