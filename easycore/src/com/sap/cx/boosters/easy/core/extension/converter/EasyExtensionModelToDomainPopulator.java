/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.util.ServicesUtil;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.apache.commons.lang3.BooleanUtils;

import java.util.HashMap;
import java.util.Map;


/**
 * This implementation class populates the attributed of {@link EasyExtension} domain from {@link EasyExtensionModel}
 */
public class EasyExtensionModelToDomainPopulator implements Populator<EasyExtensionModel, EasyExtension> {

	 private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionModelToDomainPopulator.class);

    private EasyEventService easyEventService;

    @Override
    public void populate(final EasyExtensionModel source, final EasyExtension prototype) throws ConversionException {
        ServicesUtil.validateParameterNotNullStandardMessage("source", source);
        prototype.withGroupId(source.getGroupId()).withId(source.getId()).withName(source.getName());
        Map<String, String> easyVersion = new HashMap<>();
        source.getEasyVersion().forEach((k, v) -> easyVersion.put(k.getCode().toLowerCase(), v));
        prototype.withEasyVersion(easyVersion);
        Map<String, String> version = new HashMap<>();
        source.getVersion().forEach((k, v) -> version.put(k.getCode().toLowerCase(), v));
        prototype.withVersion(version);
        Map<String, String> revision = new HashMap<>();
        source.getRevision().forEach((k, v) -> revision.put(k.getCode().toLowerCase(), v));
        prototype.withRevision(revision);
        prototype.withLastInstalledRevision(source.getLastInstalledRevision());
        prototype.withThumbnail(source.getIcon()).withDescription(source.getDescription())
                .withInstalled(BooleanUtils.isTrue(source.getInstalled()))
                .withGroovyMainPath(source.getGroovyMainPath()).withGroovyTestPath(source.getGroovyTestPath())
                .withInit(source.getInit()).withPath(source.getPath()).withRepoCode(source.getRepository().getCode())
                .withOrphaned(BooleanUtils.isTrue(source.getOrphaned())).withDocumentation(source.getDocumentation())
                .withVendor(source.getVendor()).withLocalRepo(source.getRepository() instanceof EasyLocalRepositoryModel);
        populateRequires(source, prototype);
        populateTags(source, prototype);
        populateAuthors(source, prototype);
        poplateLastEventStatus(source, prototype);
        populateInstallConfiguration(source, prototype);
    }

    private void poplateLastEventStatus(EasyExtensionModel source, EasyExtension prototype) {
        var event = easyEventService.getLatestEvent(source.getRepository().getCode(), source.getId());
        if (null != event) {
            prototype.setLastEventStatus(event.getStatus().getCode());
            prototype.setProgressPercentage(easyEventService.getCompletionProgress(event));
        }
    }

    private void populateAuthors(EasyExtensionModel source, EasyExtension prototype) {
        if (null != source.getAuthors()) {
            prototype.withAuthors(source.getAuthors());
        }
    }

    private void populateTags(EasyExtensionModel source, EasyExtension prototype) {
        if (null != source.getTags()) {
            prototype.withTags(source.getTags());
        }
    }

    private void populateRequires(EasyExtensionModel source, EasyExtension prototype) {
        if (null != source.getRequires()) {
            prototype.setRequires(new HashMap<>());
            source.getRequires().forEach((key, value) -> prototype.getRequires().put(key.getCode().toLowerCase(), value));
        }
    }

    private void populateInstallConfiguration(final EasyExtensionModel source, final EasyExtension prototype) {
       if (StringUtils.isNotEmpty(source.getInstallConfiguration())) {
      	 final ObjectMapper mapper = new ObjectMapper();
          try {
            prototype.setInstallConfiguration(mapper.readValue(source.getInstallConfiguration(), Map.class));
	       } catch (final JsonProcessingException e){
            LOG.error("Couldn't convert install configuration json into Map '{}'", source.getPk(), e);
          }
       }
   }

    public void setEasyEventService(EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }
}
