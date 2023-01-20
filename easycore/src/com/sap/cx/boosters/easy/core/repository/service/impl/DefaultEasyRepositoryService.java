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
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.converters.Converters;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.util.Utilities;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The type Default easy repository service.
 */
public class DefaultEasyRepositoryService implements EasyRepositoryService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyRepositoryService.class);

    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    private Map<String, EasyRepositoryProvider> repositoryProviders;

    private EasyCoreHelper easyCoreHelper;

    private ModelService modelService;

    private Converter<EasyRepositoryModel, EasyRepository> repositoryModelToDomainConverter;

    private EasyExtensionService easyExtensionService;

    @Override
    public void updateRepository(String code) throws EasyCoreException {
        final EasyRepositoryModel repository = getRepositoryByCode(code);
        var provider = getRepositoryProvider(repository.getItemtype());
        provider.getLatestFromRepository(repository);
        List<EasyExtension> easyExtensions = easyCoreHelper.parseEasyExtensions(repository);
        this.updateRepository(repository, easyExtensions);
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
            model.setAvailableVersion(easyCoreHelper.formatVersion(repositoryVersion,
                    domain.getAvailableVersion()));
            model.setName(domain.getName());
            model.setIcon(domain.getIcon());
            model.setDescription(domain.getDescription());
            model.setPath(domain.getPath());
            model.setInit(domain.getInit());
            model.setIcon(domain.getIcon());
            model.setDescription(domain.getDescription());
            model.setGroovyMainPath(domain.getGroovyMainPath());
            model.setGroovyTestPath(domain.getGroovyTestPath());
            model.setRepository(repo);
            return model;
        }).collect(Collectors.toSet());

        modelService.saveAll(mExSet);
    }

    private Set<Pair<EasyExtension, EasyExtensionModel>> mapExtensionDomain(Set<EasyExtensionModel> extensions, List<EasyExtension> exList) {
        return exList.stream().map(domain -> Pair.of(domain,
                extensions.stream().filter(model -> StringUtils.equals(model.getId(), domain.getId())).findFirst().orElse(null))).collect(Collectors.toSet());
    }

    /**
     * wrapping boilerplate check for repo code in method.
     *
     * @param code the code
     *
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
    public void installExtensions(EasyRepositoryModel repository, EasyExtensionActionParameters parameters, boolean onlyInstalled) throws EasyCoreException {
        EasyRepository domainRepository = repositoryModelToDomainConverter.convert(repository);
        if (null != domainRepository) {
            List<EasyExtension> extensions = domainRepository.getExtensions();
            List<EasyExtension> extensionsToInstall;
            if (onlyInstalled) {
                extensionsToInstall =
                        Objects.requireNonNullElse(extensions,
                                Collections.<EasyExtension>emptyList()).stream().filter(EasyExtension::isInstalled).collect(Collectors.toList());
            } else {
                extensionsToInstall =
                        extensions.stream().filter(extension -> !extension.isInstalled()).collect(Collectors.toList());
            }
            easyExtensionService.installExtensions(extensionsToInstall, parameters);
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
     * Sets easy extension service.
     *
     * @param easyExtensionService the easy extension service
     */
    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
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
