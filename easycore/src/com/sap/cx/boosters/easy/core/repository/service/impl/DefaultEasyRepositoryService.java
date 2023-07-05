/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.service.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.logger.EasyEventLogger;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.converters.Converters;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.stream.Collectors;

/**
 * The default implementation of {@link EasyRepositoryService}
 */
public class DefaultEasyRepositoryService implements EasyRepositoryService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyRepositoryService.class);

    /**
     * The instance of {@link GenericDao} for {@link EasyRepositoryModel}
     */
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    /**
     * The repository providers mapping for each supported easy repository type
     */
    private Map<String, EasyRepositoryProvider> repositoryProviders;

    /**
     * The instance of {@link EasyCoreHelper}
     */
    private EasyCoreHelper easyCoreHelper;

    /**
     * The instance of {@link ModelService}
     */
    private ModelService modelService;

    private Converter<EasyExtension, EasyExtensionModel> easyExtensionDomainToModelConverter;

    /**
     * The converter to convert {@link EasyRepositoryModel} to {@link EasyRepository}
     */
    private Converter<EasyRepositoryModel, EasyRepository> repositoryModelToDomainConverter;

    private EasyEventLogger easyEventLogger;

    @Override
    public void updateRepository(EasyRepositoryModel repository, String eventId, boolean updateInDB) throws EasyCoreException {
        LOG.debug("Updating repository '{}' to the latest...", repository.getCode());
        try {
            easyEventLogger.logStart(eventId, EasyEventTask.UPDATEREPOSITORY);
            easyEventLogger.logMessage(eventId, EasyEventTask.UPDATEREPOSITORY, String.format("Starting to update repository '%s' from remote...", repository.getCode()));
            this.validateRepositoryHash(repository);
            var provider = getRepositoryProvider(repository.getItemtype());
            provider.getLatestFromRepository(repository);
            List<EasyExtension> easyExtensions = easyCoreHelper.parseEasyExtensions(repository);
            if (updateInDB) {
                this.updateRepository(repository, easyExtensions);
            }
            easyEventLogger.logMessage(eventId, EasyEventTask.UPDATEREPOSITORY, String.format("Update repository '%s' from remote successfully...", repository.getCode()));
            easyEventLogger.logEnd(eventId, EasyEventTask.UPDATEREPOSITORY);
        } catch (EasyCoreException exception) {
            easyEventLogger.logError(eventId, EasyEventTask.UPDATEREPOSITORY, exception);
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
        Set<Pair<EasyExtension, EasyExtensionModel>> extensionDomainToModelPairs = mapExtensionDomain(repo.getExtensions(), exList);
        String repositoryVersion = getRepositoryVersion(repo);
        Set<EasyExtensionModel> mExSet = extensionDomainToModelPairs.stream().map(pair -> {
            EasyExtensionModel model = pair.getRight();
            EasyExtension domain = pair.getLeft();

            if (null == model) {
                model = modelService.create(EasyExtensionModel.class);
            }
            domain.setRepoCode(repo.getCode());
            domain.setRevision(Map.of(EasyCoreConstants.AVAILABLE, repositoryVersion));
            LOG.info("Convert extension '{}' ...", domain.getId());
            easyExtensionDomainToModelConverter.convert(domain, model);
            return model;
        }).collect(Collectors.toSet());

        modelService.saveAll(mExSet);

        // cleanup deleted extensions
        cleanup(repo, exList);
    }

    private void cleanup(EasyRepositoryModel repo, List<EasyExtension> exList) {
        modelService.refresh(repo);
        List<String> updatedEasyExtensionIds = exList.stream().map(EasyExtension::getId).toList();
        List<EasyExtensionModel> missingExtensions = repo.getExtensions().stream().filter(ext -> !updatedEasyExtensionIds.contains(ext.getId())).toList();
        missingExtensions.stream().filter(ext -> BooleanUtils.isTrue(ext.getInstalled())).map(this::markOrphaned).forEach(modelService::save);
        missingExtensions.stream().filter(ext -> BooleanUtils.isNotTrue(ext.getInstalled())).forEach(modelService::remove);
        LOG.debug("Updating extensions details for repository '{}' to the latest...", repo.getCode());
    }

    private EasyExtensionModel markOrphaned(EasyExtensionModel ext) {
        ext.setOrphaned(true);
        if(ext.getVersion().containsKey(ExtensionVersionType.INSTALLED)){
            ext.setVersion(Map.of(ExtensionVersionType.INSTALLED, ext.getVersion().get(ExtensionVersionType.INSTALLED)));
        }
        if(ext.getRevision().containsKey(ExtensionVersionType.INSTALLED)){
            ext.setRevision(Map.of(ExtensionVersionType.INSTALLED, ext.getRevision().get(ExtensionVersionType.INSTALLED)));
        }
        if(ext.getEasyVersion().containsKey(ExtensionVersionType.INSTALLED)){
            ext.setEasyVersion(Map.of(ExtensionVersionType.INSTALLED, ext.getEasyVersion().get(ExtensionVersionType.INSTALLED)));
        }
        if(ext.getHash().containsKey(ExtensionVersionType.INSTALLED)){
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
    private Set<Pair<EasyExtension, EasyExtensionModel>> mapExtensionDomain(Set<EasyExtensionModel> extensions, List<EasyExtension> exList) {
        return exList.stream().map(domain -> Pair.of(domain,
                extensions.stream().filter(model -> StringUtils.equals(model.getId(), domain.getId())).findFirst().orElse(null))).collect(Collectors.toSet());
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
    public EasyRepositoryProvider getRepositoryProvider(String type) {
        LOG.debug("Retrieving repository provider for repository type '{}' ...", type);
        if (repositoryProviders.containsKey(type)) {
            EasyRepositoryProvider provider = repositoryProviders.get(type);
            LOG.debug("Repository provider for repository type '{}' is ...", provider);
            return provider;
        } else {
            throw new UnsupportedOperationException(String.format("Repository type '%s' not supported.", type));
        }
    }

    @Override
    public String getRepositoryVersion(EasyRepositoryModel repository) {
        LOG.debug("Retrieving revision for repository '{}' ...", repository.getCode());
        var provider = getRepositoryProvider(repository.getItemtype());
        var revision = provider.getRepositoryVersion(repository.getLocation());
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
    public EasyRepository getRepositoryForCode(String code) {
        return repositoryModelToDomainConverter.convert(getRepositoryByCode(code));
    }

    @Override
    public void validateRepositoryHash(EasyRepositoryModel repository) throws EasyCoreException {
        LOG.debug("Validating hash for repository '{}'", repository.getCode());
        if (!getRepositoryProvider(repository.getItemtype()).isRepositoryHashValid(repository)) {
            throw new EasyCoreException("Cannot perform the action due to invalid repository state. Please fix the repository security before installation.");
        }
        LOG.debug("Validated hash for repository '{}' successfully.", repository.getCode());
    }

    /**
     * Sets repository providers.
     *
     * @param repositoryProviders the repository providers
     */
    public void setRepositoryProviders(Map<String, EasyRepositoryProvider> repositoryProviders) {
        this.repositoryProviders = repositoryProviders;
    }

    /**
     * Sets easy core helper.
     *
     * @param easyCoreHelper the easy core helper
     */
    public void setEasyCoreHelper(EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }

    /**
     * Sets model service.
     *
     * @param modelService the model service
     */
    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    /**
     * Sets repository generic dao.
     *
     * @param repositoryGenericDao the repository generic dao
     */
    public void setRepositoryGenericDao(GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    /**
     * Sets repository model to domain converter.
     *
     * @param repositoryModelToDomainConverter the repository model to domain converter
     */
    public void setRepositoryModelToDomainConverter(Converter<EasyRepositoryModel, EasyRepository> repositoryModelToDomainConverter) {
        this.repositoryModelToDomainConverter = repositoryModelToDomainConverter;
    }

    public void setEasyExtensionDomainToModelConverter(Converter<EasyExtension, EasyExtensionModel> easyExtensionDomainToModelConverter) {
        this.easyExtensionDomainToModelConverter = easyExtensionDomainToModelConverter;
    }

    public void setEasyEventLogger(EasyEventLogger easyEventLogger) {
        this.easyEventLogger = easyEventLogger;
    }
}
