/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.configuration.service.EasyConfigurationSchemaService;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import groovy.lang.Writable;
import groovy.text.SimpleTemplateEngine;
import groovy.text.Template;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;


/**
 * This implementation class populates the attributed of {@link EasyExtension} domain from {@link EasyExtensionModel}
 */
public class EasyExtensionModelToDomainPopulator implements Populator<EasyExtensionModel, EasyExtension> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionModelToDomainPopulator.class);

    private EasyEventService easyEventService;
    private EasyConfigurationSchemaService easyConfigurationSchemaService;
    private ConfigurationService configurationService;

    @Override
    public void populate(final EasyExtensionModel source, final EasyExtension prototype) throws ConversionException {
        ServicesUtil.validateParameterNotNullStandardMessage("source", source);
        prototype.withGroupId(source.getGroupId()).withId(source.getId()).withName(source.getName());
        final Map<String, String> easyVersion = new HashMap<>();
        source.getEasyVersion().forEach((k, v) -> easyVersion.put(k.getCode().toLowerCase(), v));
        prototype.withEasyVersion(easyVersion);
        final Map<String, String> version = new HashMap<>();
        source.getVersion().forEach((k, v) -> version.put(k.getCode().toLowerCase(), v));
        prototype.withVersion(version);
        prototype.withLastInstalledRevision(source.getLastInstalledRevision());
        prototype.withThumbnail(source.getIcon() != null ? source.getIcon().getURL() : EasyCoreConstants.DEFAULT_EXTENSION_ICON).withDescription(source.getDescription())
                .withInstalled(BooleanUtils.isTrue(source.getInstalled()))
                .withGroovyMainPath(source.getGroovyMainPath()).withGroovyTestPath(source.getGroovyTestPath())
                .withInit(source.getInit()).withPath(source.getPath()).withRepoCode(source.getRepository().getCode())
                .withOrphaned(BooleanUtils.isTrue(source.getOrphaned())).withDocumentation(source.getDocumentation())
                .withVendor(source.getVendor()).withLocalRepo(source.getRepository() instanceof EasyLocalRepositoryModel);
        final boolean system = source.getRepository() instanceof EasySystemGitRepositoryModel;
        final boolean lockingEnabled = configurationService.getConfiguration()
                .getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true);
        prototype.withSystem(system).withSystemLocked(system && lockingEnabled)
                .withInstallOnInit(BooleanUtils.isTrue(source.getInstallOnInit()));
        final Map<String, String> revision = new HashMap<>();
        if (system) {
            final String release = ((EasySystemGitRepositoryModel) source.getRepository()).getRelease();
            if (StringUtils.isNotEmpty(release)) {
                revision.put(ExtensionVersionType.INSTALLED.getCode().toLowerCase(), release);
            }
        }else {
            source.getRevision().forEach((k, v) -> revision.put(k.getCode().toLowerCase(), v));
        }
        prototype.withRevision(revision);
        populateRequires(source, prototype);
        populateTags(source, prototype);
        populateAuthors(source, prototype);
        populateLastEventStatus(source, prototype);
        populateConfigurationSchema(source, prototype);
        populateConfiguration(source, prototype);
    }

    private void populateLastEventStatus(final EasyExtensionModel source, final EasyExtension prototype) {
        final var event = easyEventService.getLatestEvent(source.getRepository().getCode(), source.getId());
        if (null != event) {
            prototype.setLastEventStatus(event.getStatus().getCode());
            prototype.setProgressPercentage(easyEventService.getCompletionProgress(event));
        }
    }

    private void populateAuthors(final EasyExtensionModel source, final EasyExtension prototype) {
        if (null != source.getAuthors()) {
            prototype.withAuthors(source.getAuthors());
        }
    }

    private void populateTags(final EasyExtensionModel source, final EasyExtension prototype) {
        if (null != source.getTags()) {
            prototype.withTags(source.getTags());
        }
    }

    private void populateRequires(final EasyExtensionModel source, final EasyExtension prototype) {
        if (null != source.getRequires()) {
            prototype.setRequires(new HashMap<>());
            source.getRequires().forEach((key, value) -> prototype.getRequires().put(key.getCode().toLowerCase(), value));
        }
    }

    private void populateConfigurationSchema(final EasyExtensionModel source, final EasyExtension prototype) {
        String configurationSchema = source.getConfigurationSchema();
        if (StringUtils.isNotEmpty(configurationSchema)) {
            try {
                configurationSchema = configurationSchema.replace("\"${", "${").replace("}\"", "}");

                final Map<String, Object> binding = easyConfigurationSchemaService.getVariables();
                final Template template = new SimpleTemplateEngine().createTemplate(configurationSchema);
                final Writable writable = template.make(binding);

                // Convert Writable to String
                final StringWriter stringWriter = new StringWriter();
                writable.writeTo(stringWriter);
                configurationSchema = stringWriter.toString();
            } catch (groovy.lang.MissingPropertyException exception) {
                LOG.error("Missing property '{}'", source.getId(), exception);
                //We should not throw an error to be able to recover
            } catch (ClassNotFoundException | IOException exception) {
                LOG.error("Cannot convert '{}'", source.getId(), exception);
                //We should not throw an error to be able to recover
            }

            final ObjectMapper mapper = new ObjectMapper();
            try {
                prototype.withConfigurationSchema(mapper.readValue(configurationSchema, Map.class));
            } catch (final JsonProcessingException exception) {
                LOG.error("Couldn't convert install configuration json into Map '{}'", source.getId(), exception);
            }
        }
    }

    private void populateConfiguration(final EasyExtensionModel source, final EasyExtension prototype) {
        if (StringUtils.isNotEmpty(source.getConfiguration())) {
            final ObjectMapper mapper = new ObjectMapper();
            try {
                prototype.withConfiguration(mapper.readValue(source.getConfiguration(), mapper.getTypeFactory()
                        .constructParametricType(LinkedHashMap.class, String.class, Object.class)));
            } catch (final JsonProcessingException exception) {
                LOG.error("Couldn't convert install configuration json into Map '{}'", source.getId(), exception);
            }
        }
    }

    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }

    public void setEasyConfigurationSchemaService(final EasyConfigurationSchemaService easyConfigurationSchemaService) {
        this.easyConfigurationSchemaService = easyConfigurationSchemaService;
    }

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

}
