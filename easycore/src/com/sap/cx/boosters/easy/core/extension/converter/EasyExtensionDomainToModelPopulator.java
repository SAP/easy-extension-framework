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
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import de.hybris.platform.catalog.model.CatalogUnawareMediaModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.media.MediaService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.URI;
import java.util.EnumMap;
import java.util.List;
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

    private GenericDao<CatalogUnawareMediaModel> easyIconGenericDao;

    private EasyCoreHelper easyCoreHelper;

    private ModelService modelService;
    private MediaService mediaService;

    private static final String DEFAULT_THUMBNAIL_FILENAME = "thumbnail.png";
    private static final String IMAGES_FOLDER_QUALIFIER = "images";

    @Override
    public void populate(final EasyExtension source, final EasyExtensionModel prototype) throws ConversionException {
        ServicesUtil.validateParameterNotNullStandardMessage("source", source);
        ServicesUtil.validateParameterNotNullStandardMessage("source.repoCode", source.getRepoCode());
        if (null == prototype.getGroupId() || !Strings.CS.equals(prototype.getGroupId(), source.getGroupId())) {
            prototype.setGroupId(source.getGroupId());
        }
        if (null == prototype.getId() || !Strings.CS.equals(prototype.getId(), source.getId())) {
            prototype.setId(source.getId());
        }
        prototype.setName(source.getName());
        prototype.setDescription(source.getDescription());
        prototype.setPath(source.getPath());
        if (null != source.getInit() && !Strings.CS.equals(prototype.getInit(), source.getInit())) {
            prototype.setInit(source.getInit());
        }
        prototype.setGroovyMainPath(Objects.requireNonNullElse(source.getGroovyMainPath(), DEFAULT_GROOVY_MAIN_SRC));
        prototype.setGroovyTestPath(Objects.requireNonNullElse(source.getGroovyTestPath(), DEFAULT_GROOVY_TEST_SRC));
        prototype.setOrphaned(false);
        prototype.setRequiredForStartup(source.isRequiredForStartup());
        prototype.setTags(source.getTags());
        prototype.setAuthors(source.getAuthors());
        prototype.setVendor(source.getVendor());
        prototype.setDocumentation(source.getDocumentation());
        if (null == prototype.getRepository()) {
            prototype.setRepository(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, source.getRepoCode())).getFirst());
        }
        setInstallOnInit(source, prototype);
        setIcon(source, prototype);
        setRequires(source, prototype);
        setVersion(source, prototype);
        setEasyVersion(source, prototype);
        setRevision(source, prototype);
        setRelease(source, prototype);
        setConfigurationSchema(source, prototype);
        setInstallConfiguration(source, prototype);
        setHash(prototype);
    }

    /**
     * Only extensions of a system repository are installed on initialization. The same extension can also be in another
     * repository, for example in a local clone for development. There the flag must not stop the update.
     */
    private void setInstallOnInit(final EasyExtension source, final EasyExtensionModel prototype) {
        final boolean systemRepository = prototype.getRepository() instanceof EasySystemGitRepositoryModel;
        if (source.isInstallOnInit() && !systemRepository) {
            LOG.info("Ignoring installOnInit of extension '{}': repository '{}' is not a system repository", source.getId(), source.getRepoCode());
        }
        prototype.setInstallOnInit(source.isInstallOnInit() && systemRepository);
    }

    private void setIcon(final EasyExtension source, final EasyExtensionModel prototype) {
        if (prototype.getIcon() != null) {
            return;
        }
        final String extensionDir = easyCoreHelper.getRepositoryDirectory(prototype);
        String thumbnail = source.getThumbnail();
        if (thumbnail == null && extensionDir != null) {
            final File defaultThumbnail = new File(extensionDir, DEFAULT_THUMBNAIL_FILENAME);
            if (defaultThumbnail.exists()) {
                thumbnail = DEFAULT_THUMBNAIL_FILENAME;
            }
        }
        if (thumbnail == null) {
            return;
        }
        final CatalogUnawareMediaModel media = getOrCreateIcon("%s_%s_icon".formatted(source.getRepoCode(), source.getId()));
        if (URI.create(thumbnail).isAbsolute()) {
            media.setURL(thumbnail);
            modelService.save(media);
        } else {
            final File thumbnailFile = new File(extensionDir, thumbnail);
            try {
                media.setFolder(mediaService.getFolder(IMAGES_FOLDER_QUALIFIER));
            } catch (final UnknownIdentifierException e) {
                // Not each shop has this folder. An icon is no reason to stop the update of the repository
                LOG.debug("Media folder '{}' not found, using the default folder", IMAGES_FOLDER_QUALIFIER, e);
            }
            modelService.save(media);
            if (thumbnailFile.exists()) {
                try (final FileInputStream stream = new FileInputStream(thumbnailFile)) {
                    mediaService.setStreamForMedia(media, stream, thumbnail, "image/png");
                } catch (final IOException e) {
                    LOG.error("Failed to upload thumbnail for extension '{}'", source.getId(), e);
                }
            } else {
                LOG.warn("Thumbnail file not found for extension '{}': {}", source.getId(), thumbnailFile.getAbsolutePath());
            }
        }
        prototype.setIcon(media);
    }

    /**
     * The icon is saved before its extension. If the update then fails, or the extension is removed later, the icon stays.
     */
    private CatalogUnawareMediaModel getOrCreateIcon(final String code) {
        final List<CatalogUnawareMediaModel> icons = easyIconGenericDao.find(Map.of(CatalogUnawareMediaModel.CODE, code));
        if (!icons.isEmpty()) {
            return icons.getFirst();
        }
        final CatalogUnawareMediaModel icon = modelService.create(CatalogUnawareMediaModel.class);
        icon.setCode(code);
        return icon;
    }

    private void setHash(final EasyExtensionModel prototype) {
        if (null == prototype.getHash() || prototype.getHash().isEmpty()) {
            prototype.setHash(new EnumMap<>(ExtensionVersionType.class));
        } else {
            prototype.setHash(new EnumMap<>(prototype.getHash()));
        }
        prototype.getHash().put(ExtensionVersionType.AVAILABLE, easyCoreHelper.getHashForDirectory(easyCoreHelper.getRepositoryDirectory(prototype)));
    }

    private void setVersion(final EasyExtension source, final EasyExtensionModel prototype) {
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

    private void setEasyVersion(final EasyExtension source, final EasyExtensionModel prototype) {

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

    private void setRevision(final EasyExtension source, final EasyExtensionModel prototype) {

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

    /**
     * The repository can move to another release later, so each extension keeps the one that its available revision comes from.
     */
    private void setRelease(final EasyExtension source, final EasyExtensionModel prototype) {
        if (null == source.getRevision() || !(prototype.getRepository() instanceof EasySystemGitRepositoryModel repository)) {
            return;
        }
        final Map<ExtensionVersionType, String> release = new EnumMap<>(ExtensionVersionType.class);
        release.putAll(MapUtils.emptyIfNull(prototype.getRelease()));
        release.remove(ExtensionVersionType.AVAILABLE);
        if (StringUtils.isNotBlank(repository.getRelease())) {
            release.put(ExtensionVersionType.AVAILABLE, repository.getRelease());
        }
        prototype.setRelease(release);
    }

    private void setRequires(final EasyExtension source, final EasyExtensionModel prototype) {
        if (null != source.getRequires()) {
            prototype.setRequires(new EnumMap<>(ExtensionDependencyType.class));
            source.getRequires().forEach((key, value) -> prototype.getRequires().put(ExtensionDependencyType.valueOf(key.toUpperCase()), value));
        }
    }

    private void setConfigurationSchema(final EasyExtension source, final EasyExtensionModel prototype) {
       if(null != source.getConfigurationSchema()) {
          final ObjectWriter ow = new ObjectMapper().writerWithDefaultPrettyPrinter();
          try {
         	 prototype.setConfigurationSchema(ow.writeValueAsString(source.getConfigurationSchema()));
          } catch (final JsonProcessingException exception){
         	 LOG.error("Couldn't convert install configuration into json '{}'", source.getId(), exception);
          }
   	 }
    }

    private void setInstallConfiguration(final EasyExtension source, final EasyExtensionModel prototype) {
        if (null != source.getConfiguration()) {
            final ObjectWriter ow = new ObjectMapper().writerWithDefaultPrettyPrinter();
            try {
                prototype.setConfiguration(ow.writeValueAsString(source.getConfiguration()));
            } catch (final JsonProcessingException exception) {
                LOG.error("Couldn't convert install configuration into json '{}'", source.getId(), exception);
            }
        }
    }

    public void setEasyCoreHelper(final EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }

    public void setRepositoryGenericDao(final GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    public void setEasyIconGenericDao(final GenericDao<CatalogUnawareMediaModel> easyIconGenericDao) {
        this.easyIconGenericDao = easyIconGenericDao;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setMediaService(final MediaService mediaService) {
        this.mediaService = mediaService;
    }
}
