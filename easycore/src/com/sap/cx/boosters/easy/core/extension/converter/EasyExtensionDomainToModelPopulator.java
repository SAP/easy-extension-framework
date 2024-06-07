/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.DEFAULT_GROOVY_MAIN_SRC;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.DEFAULT_GROOVY_TEST_SRC;


/**
 * This implementation class populates the attributed of {@link EasyExtension} domain from {@link EasyExtensionModel}
 */
public class EasyExtensionDomainToModelPopulator implements Populator<EasyExtension, EasyExtensionModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionDomainToModelPopulator.class);

    /**
     * The instance of {@link GenericDao} for {@link EasyRepositoryModel}
     */
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    private EasyCoreHelper easyCoreHelper;

    @Override
    public void populate(final EasyExtension source, final EasyExtensionModel prototype) throws ConversionException {
        ServicesUtil.validateParameterNotNullStandardMessage("source", source);
        ServicesUtil.validateParameterNotNullStandardMessage("source.repoCode", source.getRepoCode());
        if (null == prototype.getGroupId() || !StringUtils.equals(prototype.getGroupId(), source.getGroupId())) {
            prototype.setGroupId(source.getGroupId());
        }
        if (null == prototype.getId() || !StringUtils.equals(prototype.getId(), source.getId())) {
            prototype.setId(source.getId());
        }
        prototype.setName(source.getName());
        prototype.setDescription(source.getDescription());
        prototype.setIcon(source.getThumbnail());
        prototype.setPath(source.getPath());
        if (null != source.getInit() && !StringUtils.equals(prototype.getInit(), source.getInit())) {
            prototype.setInit(source.getInit());
        }
        prototype.setIcon(source.getThumbnail());
        prototype.setGroovyMainPath(Objects.requireNonNullElse(source.getGroovyMainPath(), DEFAULT_GROOVY_MAIN_SRC));
        prototype.setGroovyTestPath(Objects.requireNonNullElse(source.getGroovyTestPath(), DEFAULT_GROOVY_TEST_SRC));
        prototype.setOrphaned(false);
        prototype.setTags(source.getTags());
        prototype.setAuthors(source.getAuthors());
        prototype.setVendor(source.getVendor());
        prototype.setDocumentation(source.getDocumentation());
        if (null == prototype.getRepository()) {
            prototype.setRepository(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, source.getRepoCode())).get(0));
        }
        setRequires(source, prototype);
        setVersion(source, prototype);
        setEasyVersion(source, prototype);
        setRevision(source, prototype);
        setConfigurationSchema(source, prototype);
        setInstallConfiguration(source, prototype);
        setHash(prototype);
    }

    private void setHash(EasyExtensionModel prototype) {
        if (null == prototype.getHash() || prototype.getHash().isEmpty()) {
            prototype.setHash(new EnumMap<>(ExtensionVersionType.class));
        } else {
            prototype.setHash(new EnumMap<>(prototype.getHash()));
        }
        prototype.getHash().put(ExtensionVersionType.AVAILABLE, easyCoreHelper.getHashForDirectory(easyCoreHelper.getRepositoryDirectory(prototype)));
    }

    private void setVersion(EasyExtension source, EasyExtensionModel prototype) {
        if (null != source.getVersion()) {
            if (null == prototype.getVersion() || prototype.getVersion().isEmpty()) {
                prototype.setVersion(new EnumMap<>(ExtensionVersionType.class));
            } else {
                prototype.setVersion(new EnumMap<>(prototype.getVersion()));
            }
            if (source.getVersion() instanceof String version) {
                prototype.getVersion().put(ExtensionVersionType.AVAILABLE, version);
            } else if (source.getVersion() instanceof Map<?, ?> versionMap) {
                versionMap.forEach((key, value) -> prototype.getVersion().put(ExtensionVersionType.valueOf(key.toString().toUpperCase()), value.toString()));
            }
        }
    }

    private void setEasyVersion(EasyExtension source, EasyExtensionModel prototype) {

        if (null != source.getEasyVersion()) {
            if (null == prototype.getEasyVersion() || prototype.getEasyVersion().isEmpty()) {
                prototype.setEasyVersion(new EnumMap<>(ExtensionVersionType.class));
            } else {
                prototype.setEasyVersion(new EnumMap<>(prototype.getEasyVersion()));
            }
            if (source.getEasyVersion() instanceof String version) {
                prototype.getEasyVersion().put(ExtensionVersionType.AVAILABLE, version);
            } else if (source.getEasyVersion() instanceof Map<?, ?> versionMap) {
                versionMap.forEach((key, value) -> prototype.getEasyVersion().put(ExtensionVersionType.valueOf(key.toString().toUpperCase()), value.toString()));
            }
        }
    }

    private void setRevision(EasyExtension source, EasyExtensionModel prototype) {

        if (null != source.getRevision()) {
            if (null == prototype.getRevision() || prototype.getRevision().isEmpty()) {
                prototype.setRevision(new EnumMap<>(ExtensionVersionType.class));
            } else {
                prototype.setRevision(new EnumMap<>(prototype.getRevision()));
            }
            if (source.getRevision() instanceof String revision) {
                prototype.getRevision().put(ExtensionVersionType.AVAILABLE, revision);
            } else if (source.getRevision() instanceof Map<?, ?> revisionMap) {
                revisionMap.forEach((key, value) -> prototype.getRevision().put(ExtensionVersionType.valueOf(key.toString().toUpperCase()), value.toString()));
            }
        }
    }

    private void setRequires(EasyExtension source, EasyExtensionModel prototype) {
        if (null != source.getRequires()) {
            prototype.setRequires(new EnumMap<>(ExtensionDependencyType.class));
            source.getRequires().forEach((key, value) -> prototype.getRequires().put(ExtensionDependencyType.valueOf(key.toUpperCase()), value));
        }
    }

    private void setConfigurationSchema(final EasyExtension source, final EasyExtensionModel prototype) {
    LOG.info(source.getName() + " setConfigurationSchema: " + source.getConfigurationSchema());
       if(null != source.getConfigurationSchema()) {
          final ObjectWriter ow = new ObjectMapper().writer().withDefaultPrettyPrinter();
          try {
         	 prototype.setConfigurationSchema(ow.writeValueAsString(source.getConfigurationSchema()));
          } catch (final JsonProcessingException e){
         	 LOG.error("Couldn't convert install configuration into json '{}'", source.getId(), e);
          }
   	 }
    }

    private void setInstallConfiguration(final EasyExtension source, final EasyExtensionModel prototype) {
        if (null != source.getConfiguration()) {
            final ObjectWriter ow = new ObjectMapper().writer().withDefaultPrettyPrinter();
            try {
                prototype.setConfiguration(ow.writeValueAsString(source.getConfiguration()));
            } catch (final JsonProcessingException e) {
                LOG.error("Couldn't convert install configuration into json '{}'", source.getId(), e);
            }
        }
    }

    public void setEasyCoreHelper(EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }

    public void setRepositoryGenericDao(GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }
}
