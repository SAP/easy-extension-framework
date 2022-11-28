package com.sap.cx.boosters.easy.core.tasks.install;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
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
import java.time.Duration;
import java.time.Instant;

public class EasyExtensionInitScriptTask implements EasyExtensionTask {
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionInitScriptTask.class);

    @Override
    public EasyExtensionTaskResult perform(EasyExtension easyExtension, EasyExtensionReloadParameters parameters) throws EasyCoreException {
        if (parameters.shouldInitScript()) {
            final String initRelativeFilePath = easyExtension.getInit();
            if (StringUtils.isEmpty(initRelativeFilePath)) {
                LOG.debug("There is no init script configured to import for extension '{}'", easyExtension.getId());
                return EasyExtensionTaskResult.SUCCESS;
            }

            final var initFile = new File(easyExtension.getGroovySrcExtensionPath() + File.separator + initRelativeFilePath);
            if (!initFile.exists()) {
                LOG.error("Init Easy Extension {} failed. File '{}' is missing.", easyExtension.getName(), initRelativeFilePath);
                throw new EasyCoreException("Init Easy Extension failed.");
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
                LOG.debug("Easy Extension {} initialized in {} ms", easyExtension.getName(), timeElapsed.toMillis());
            } catch (final Exception e) {
                LOG.error("Init Easy Extension {}", easyExtension.getName(), e);
                throw new EasyCoreException("Init Easy Extension failed.", e);
            }
        } else {
            LOG.debug("Reload parameters disabled init script for easy extension : {}", easyExtension.getId());
        }
        return EasyExtensionTaskResult.SUCCESS;
    }
}
