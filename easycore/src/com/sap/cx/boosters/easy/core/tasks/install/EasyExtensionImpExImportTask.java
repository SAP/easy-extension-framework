package com.sap.cx.boosters.easy.core.tasks.install;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyImportService;
import com.sap.cx.boosters.easy.core.tasks.EasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.spring.HybrisContextLoaderListener;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
import org.apache.commons.lang3.StringUtils;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Stream;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_BEANS_GROOVY;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_IMPEX_FILENAME;
import static org.springframework.util.ReflectionUtils.findField;
import static org.springframework.util.ReflectionUtils.makeAccessible;

public class EasyExtensionImpExImportTask implements EasyExtensionTask {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionImpExImportTask.class);

    private EasyImportService easyImportService;

    @Override
    public EasyExtensionTaskResult perform(EasyExtension easyExtension, EasyExtensionReloadParameters parameters) throws EasyCoreException {
        if (parameters.shouldInitImpex()) {
            final String file = easyExtension.getPath() + File.separator + EASY_IMPEX_FILENAME;
            final var impexFile = new File(file);

            if (!impexFile.exists()) {
                LOG.debug("Impex file '{}' doesn't exist in easy extension '{}'.", file, easyExtension.getId());
            } else {
                easyImportService.importImpexFile(impexFile, false);
            }
        } else {
            LOG.debug("Reload parameters disabled ImpEx import for easy extension : {}", easyExtension.getId());
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    public void setEasyImportService(EasyImportService easyImportService) {
        this.easyImportService = easyImportService;
    }
}
