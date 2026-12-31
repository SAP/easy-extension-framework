/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.helper.EasyHelper;
import com.sap.cx.boosters.easy.core.installer.EasyInstallerWizardService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.converters.Converters;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.Strings;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The default implementation of {@link EasyRepositoryService}
 */
public class DefaultEasyRepositoryService implements EasyRepositoryService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyRepositoryService.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * The instance of {@link EasyInstallerWizardService}
     */
    private EasyInstallerWizardService easyInstallerWizardService;

    /**
     * The instance of {@link GenericDao} for {@link EasyRepositoryModel}
     */
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    /**
     * The repository providers mapping for each supported easy repository type
     */
    private Map<String, EasyRepositoryProvider<EasyRepositoryModel>> repositoryProviders;

    /**
     * The instance of {@link EasyHelper}
     */
    private EasyHelper easyHelper;

    /**
     * The instance of {@link ModelService}
     */
    private ModelService modelService;

    private Converter<EasyExtension, EasyExtensionModel> easyExtensionDomainToModelConverter;

    /**
     * The converter to convert {@link EasyRepositoryModel} to {@link EasyRepository}
     */
    private Converter<EasyRepositoryModel, EasyRepository> repositoryModelToDomainConverter;

    private EasyLogger easyLogger;

    @Override
    public void updateRepository(final EasyRepositoryModel repository, final EasyLocalEventModel event, final boolean updateInDB) throws EasyCoreException {
        LOG.debug("Updating repository '{}' to the latest...", repository.getCode());
        try {
            easyLogger.logStart(event, EasyExtensionTaskType.UPDATEREPOSITORY);
            easyLogger.logMessage(event, EasyExtensionTaskType.UPDATEREPOSITORY, String.format("Starting to update repository '%s' from remote...", repository.getCode()));
            final var provider = getRepositoryProvider(repository.getItemtype());
            provider.getLatestFromRepository(repository);
            final List<EasyExtension> easyExtensions = easyHelper.parseEasyExtensions(repository);
            if (updateInDB) {
                this.updateRepository(repository, easyExtensions);
            }
            easyLogger.logMessage(event, EasyExtensionTaskType.UPDATEREPOSITORY, String.format("Update repository '%s' from remote successfully...", repository.getCode()));
            easyLogger.logEnd(event, EasyExtensionTaskType.UPDATEREPOSITORY);
        } catch (EasyCoreException | RuntimeException exception) {
            // Without this the event stays in the state RUNNING, and the repository can never be updated again
            easyLogger.logError(event, EasyExtensionTaskType.UPDATEREPOSITORY, exception);
            throw exception;
        }
        LOG.debug("Updated repository '{}' to the latest...", repository.getCode());
    }

    /**
     * Updates DB with all new detected {@link EasyExtensionModel} in repository folder.
     *
     * @param repo   the repo
     * @param exList the ex list
     */
    protected void updateRepository(final EasyRepositoryModel repo, final List<EasyExtension> exList) {
        LOG.debug("Updating extensions details for repository '{}' to the latest...", repo.getCode());
        final Set<Pair<EasyExtension, EasyExtensionModel>> extensionDomainToModelPairs = mapExtensionDomain(repo.getExtensions(), exList);
        final String repositoryVersion = getRepositoryVersion(repo);
        final Set<EasyExtensionModel> mExSet = extensionDomainToModelPairs.stream().map(pair -> {
            EasyExtensionModel model = pair.getRight();
            final EasyExtension domain = pair.getLeft();

            if (null == model) {
                model = modelService.create(EasyExtensionModel.class);
            }
            domain.setRepoCode(repo.getCode());
            domain.setRevision(Map.of(EasyCoreConstants.AVAILABLE, repositoryVersion));
            this.getEasyExtensionDomainToModelConverter().convert(domain, model);

            try {
                final Map<String, Object> configurationSchema = this.getEasyInstallerWizardService().getConfigurationSchema(model);
                if (MapUtils.isNotEmpty(configurationSchema)) {
                    model.setConfigurationSchema(OBJECT_MAPPER.writeValueAsString(configurationSchema));
                }
            } catch (EasyCoreException exception) {
                throw new EasySystemException(String.format("failed to retrieve configuration schema for easy extension '%s'", model.getId()), exception);
            } catch (JsonProcessingException exception) {
                LOG.error("Error converting configuration schema to JSON", exception);
            }

            return model;
        }).collect(Collectors.toSet());

        modelService.saveAll(mExSet);

        // cleanup deleted extensions
        cleanup(repo, exList);
        LOG.debug("Updating extensions details for repository '{}' to the latest...", repo.getCode());
    }

    private void cleanup(final EasyRepositoryModel repo, final List<EasyExtension> exList) {
        modelService.refresh(repo);
        final List<String> updatedEasyExtensionIds = exList.stream().map(EasyExtension::getId).toList();
        final List<EasyExtensionModel> missingExtensions = repo.getExtensions().stream().filter(ext -> !updatedEasyExtensionIds.contains(ext.getId())).toList();
        final List<EasyExtensionModel> orphaned = missingExtensions.stream().filter(ext -> BooleanUtils.isTrue(ext.getInstalled())).map(this::markOrphaned).toList();
        if (!orphaned.isEmpty()) {
            modelService.saveAll(orphaned);
        }
        missingExtensions.stream().filter(ext -> BooleanUtils.isNotTrue(ext.getInstalled())).forEach(modelService::remove);
    }

    private EasyExtensionModel markOrphaned(final EasyExtensionModel ext) {
        ext.setOrphaned(true);
        if (ext.getVersion().containsKey(ExtensionVersionType.INSTALLED)) {
            ext.setVersion(Map.of(ExtensionVersionType.INSTALLED, ext.getVersion().get(ExtensionVersionType.INSTALLED)));
        }
        if (ext.getRevision().containsKey(ExtensionVersionType.INSTALLED)) {
            ext.setRevision(Map.of(ExtensionVersionType.INSTALLED, ext.getRevision().get(ExtensionVersionType.INSTALLED)));
        }
        if (MapUtils.emptyIfNull(ext.getRelease()).containsKey(ExtensionVersionType.INSTALLED)) {
            ext.setRelease(Map.of(ExtensionVersionType.INSTALLED, ext.getRelease().get(ExtensionVersionType.INSTALLED)));
        }
        if (ext.getEasyVersion().containsKey(ExtensionVersionType.INSTALLED)) {
            ext.setEasyVersion(Map.of(ExtensionVersionType.INSTALLED, ext.getEasyVersion().get(ExtensionVersionType.INSTALLED)));
        }
        if (ext.getHash().containsKey(ExtensionVersionType.INSTALLED)) {
            ext.setHash(Map.of(ExtensionVersionType.INSTALLED, ext.getHash().get(ExtensionVersionType.INSTALLED)));
        }
        return ext;
    }

    /**
     * gets the pairs of {@link EasyExtension} to {@link EasyExtensionModel}
     *
     * @param extensions the list of extension models
     * @param exList     the list of extension domains
     * @return the pairs of {@link EasyExtension} to {@link EasyExtensionModel}
     */
    private Set<Pair<EasyExtension, EasyExtensionModel>> mapExtensionDomain(final Set<EasyExtensionModel> extensions, final List<EasyExtension> exList) {
        return exList.stream().map(domain -> Pair.of(domain,
                extensions.stream().filter(model -> Strings.CS.equals(model.getId(), domain.getId())).findFirst().orElse(null))).collect(Collectors.toSet());
    }

    @Override
    public EasyRepositoryModel getRepositoryByCode(final String code) {
        LOG.debug("Retrieving repository '{}' details..", code);
        final List<EasyRepositoryModel> repoList = repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, code));
        final Optional<EasyRepositoryModel> r = repoList.stream().findFirst();
        if (r.isEmpty()) {
            throw new UnknownIdentifierException(String.format("repository with code: %s does not exist", code));
        }
        LOG.debug("Retrieved repository '{}' details..", code);
        return r.get();
    }

    @Override
    public EasyRepositoryProvider<EasyRepositoryModel> getRepositoryProvider(final String type) {
        LOG.debug("Retrieving repository provider for repository type '{}' ...", type);
        if (repositoryProviders.containsKey(type)) {
            final EasyRepositoryProvider<EasyRepositoryModel> provider = repositoryProviders.get(type);
            LOG.debug("Repository provider for repository type '{}' is {}", type, provider);
            return provider;
        } else {
            throw new UnsupportedOperationException(String.format("Repository type '%s' not supported.", type));
        }
    }

    @Override
    public String getRepositoryVersion(final EasyRepositoryModel repository) {
        LOG.debug("Retrieving revision for repository '{}' ...", repository.getCode());
        final var provider = getRepositoryProvider(repository.getItemtype());
        final var revision = provider.getRepositoryVersion(repository);
        LOG.debug("Revision for repository '{}' is '{}' ...", repository.getCode(), revision);
        return revision;
    }

    @Override
    public List<EasyRepository> getRepositories() {
        LOG.debug("Retrieving all valid repositories...");

        final List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Map.of(EasyRepositoryModel.VALIDATED,
                true));
        LOG.debug("Retrieving '{}' valid repositories...", repositories.size());
        return Converters.convertAll(repositories, repositoryModelToDomainConverter);
    }

    @Override
    public EasyRepository getRepositoryForCode(final String code) {
        return repositoryModelToDomainConverter.convert(getRepositoryByCode(code));
    }

    @Override
    public List<String> getAvailableReleases(final String code) throws EasyCoreException {
        final EasyRepositoryModel repository = getRepositoryByCode(code);
        return getRepositoryProvider(repository.getItemtype()).getAvailableReleases(repository);
    }

    /**
     * Sets repository providers.
     *
     * @param repositoryProviders the repository providers
     */
    public void setRepositoryProviders(final Map<String, EasyRepositoryProvider<EasyRepositoryModel>> repositoryProviders) {
        this.repositoryProviders = repositoryProviders;
    }

    /**
     * Sets easy core helper.
     *
     * @param easyHelper the easy core helper
     */
    public void setEasyHelper(final EasyHelper easyHelper) {
        this.easyHelper = easyHelper;
    }

    /**
     * Sets model service.
     *
     * @param modelService the model service
     */
    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    /**
     * Sets repository generic dao.
     *
     * @param repositoryGenericDao the repository generic dao
     */
    public void setRepositoryGenericDao(final GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    /**
     * Sets repository model to domain converter.
     *
     * @param repositoryModelToDomainConverter the repository model to domain converter
     */
    public void setRepositoryModelToDomainConverter(final Converter<EasyRepositoryModel, EasyRepository> repositoryModelToDomainConverter) {
        this.repositoryModelToDomainConverter = repositoryModelToDomainConverter;
    }

    public void setEasyExtensionDomainToModelConverter(final Converter<EasyExtension, EasyExtensionModel> easyExtensionDomainToModelConverter) {
        this.easyExtensionDomainToModelConverter = easyExtensionDomainToModelConverter;
    }

    public void setEasyLogger(final EasyLogger easyLogger) {
        this.easyLogger = easyLogger;
    }

    public void setEasyInstallerWizardService(final EasyInstallerWizardService easyInstallerWizardService) {
        this.easyInstallerWizardService = easyInstallerWizardService;
    }

    public EasyInstallerWizardService getEasyInstallerWizardService() {
        return easyInstallerWizardService;
    }

    public Converter<EasyExtension, EasyExtensionModel> getEasyExtensionDomainToModelConverter() {
        return easyExtensionDomainToModelConverter;
    }
}
