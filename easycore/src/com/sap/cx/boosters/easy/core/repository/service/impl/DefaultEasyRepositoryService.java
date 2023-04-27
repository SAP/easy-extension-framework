/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.service.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.converters.Converters;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.security.NoSuchAlgorithmException;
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

    /**
     * The converter to convert {@link EasyRepositoryModel} to {@link EasyRepository}
     */
    private Converter<EasyRepositoryModel, EasyRepository> repositoryModelToDomainConverter;

    @Override
    public void updateRepository(String code, boolean updateInDB) throws EasyCoreException {
        this.validateRepositoryHash(code);
        final EasyRepositoryModel repository = getRepositoryByCode(code);
        var provider = getRepositoryProvider(repository.getItemtype());
        provider.getLatestFromRepository(repository);
        List<EasyExtension> easyExtensions = easyCoreHelper.parseEasyExtensions(repository);
        if (updateInDB) {
            this.updateRepository(repository, easyExtensions);
        }
    }

    /**
     * Updates DB with all new detected {@link EasyExtensionModel} in repository folder.
     *
     * @param repo   the repo
     * @param exList the ex list
     */
    protected void updateRepository(final EasyRepositoryModel repo, final List<EasyExtension> exList) {
        Set<Pair<EasyExtension, EasyExtensionModel>> extensionDomainToModelPairs = mapExtensionDomain(repo.getExtensions(), exList);
        String repositoryVersion = getRepositoryVersion(repo);
        Set<EasyExtensionModel> mExSet = extensionDomainToModelPairs.stream().map(pair -> {
            EasyExtensionModel model = pair.getRight();
            EasyExtension domain = pair.getLeft();
            if (null == model) {
                model = modelService.create(EasyExtensionModel.class);
            }
            model.setId(domain.getId());
            model.setGroupId(domain.getGroupId());
            model.setAvailableVersion(easyCoreHelper.formatVersion(repositoryVersion,
                    domain.getAvailableVersion()));
            model.setName(domain.getName());
            model.setDescription(domain.getDescription());
            model.setPath(domain.getPath());
            if(null!=domain.getInit()) {
                model.setInit(domain.getInit());
            }
            model.setIcon(domain.getThumbnail());
            model.setDescription(domain.getDescription());
            model.setGroovyMainPath(domain.getGroovyMainPath());
            model.setGroovyTestPath(domain.getGroovyTestPath());
            model.setOrphaned(false);
            model.setRequiredCommerceExtensions(Set.copyOf(Objects.requireNonNullElse(domain.getRequiresCommerceExtensions(), Collections.emptyList())));
            model.setRequiredEasyExtensions(Set.copyOf(Objects.requireNonNullElse(domain.getRequiresEasyExtensions(), Collections.emptyList())));
            model.setTags(Set.copyOf(Objects.requireNonNullElse(domain.getTags(), Collections.emptyList())));
            model.setAuthors(Set.copyOf(Objects.requireNonNullElse(domain.getAuthors(), Collections.emptyList())));
            model.setVendor(domain.getVendor());
            model.setDocumentation(domain.getDocumentation());
            model.setRepository(repo);
            try {
                domain.setRepoCode(repo.getCode());
                model.setRepoVersionHash(easyCoreHelper.getHashForDirectory(easyCoreHelper.getRepositoryDirectory(domain)));
            } catch (IOException | NoSuchAlgorithmException exception) {
                LOG.error("Couldn't calculate repository version hash for easy extension '{}'", domain.getId(), exception);
            }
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
        List<EasyExtensionModel> orphanedExtensions = new ArrayList<>();
        List<EasyExtensionModel> toDelete = new ArrayList<>();
        missingExtensions.forEach(ext -> {
            if (BooleanUtils.isTrue(ext.getInstalled())) {
                ext.setOrphaned(true);
                ext.setAvailableVersion(null);
                orphanedExtensions.add(ext);
            } else {
                toDelete.add(ext);
            }
        });
        if (!orphanedExtensions.isEmpty()) {
            modelService.saveAll(orphanedExtensions);
        }
        if (!toDelete.isEmpty()) {
            modelService.removeAll(toDelete);
        }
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

    /**
     * wrapping boilerplate check for repo code in method.
     *
     * @param code the code
     * @return the repository by code
     */
    protected EasyRepositoryModel getRepositoryByCode(final String code) {
        final List<EasyRepositoryModel> repoList = repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, code));
        final Optional<EasyRepositoryModel> r = repoList.stream().findFirst();
        if (r.isEmpty()) {
            throw new NoSuchElementException(String.format("repository with code: %s does not exist", code));
        }
        return r.get();
    }

    /**
     * Sets repository providers.
     *
     * @param repositoryProviders the repository providers
     */
    public void setRepositoryProviders(Map<String, EasyRepositoryProvider> repositoryProviders) {
        this.repositoryProviders = repositoryProviders;
    }

    @Override
    public EasyRepositoryProvider getRepositoryProvider(String type) {
        if (repositoryProviders.containsKey(type)) {
            return repositoryProviders.get(type);
        } else {
            throw new UnsupportedOperationException(String.format("Repository type '%s' not supported.", type));
        }
    }

    @Override
    public String getRepositoryVersion(EasyRepositoryModel repository) {
        var provider = getRepositoryProvider(repository.getItemtype());
        return provider.getRepositoryVersion(repository.getLocation());
    }

    @Override
    public List<EasyRepository> getRepositories() {
        final List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Map.of(EasyRepositoryModel.VALIDATED,
                true));
        return Converters.convertAll(repositories, repositoryModelToDomainConverter);
    }

    @Override
    public EasyRepository getRepositoryForCode(String code) {
        return repositoryModelToDomainConverter.convert(getRepositoryByCode(code));
    }

    @Override
    public void validateRepositoryHash(String code) throws EasyCoreException {
        EasyRepositoryModel repository = getRepositoryByCode(code);
        if (!getRepositoryProvider(repository.getItemtype()).isRepositoryHashValid(repository)) {
            throw new EasyCoreException("Cannot perform the action due to invalid repository state. Please fix the repository security before installation.");
        }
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
}
