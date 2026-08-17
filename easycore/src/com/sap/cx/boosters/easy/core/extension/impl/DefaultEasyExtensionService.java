/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.internal.dao.SortParameters;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNullStandardMessage;

/**
 * The default implementation class for {@link EasyExtensionService} to perform the following operations for an
 * extension:
 * <ul>
 *     <li>installation/re-installation of multiple extensions</li>
 *     <li>installation/re-installation of single extension</li>
 *     <li>uninstallation of single extension</li>
 * </ul>
 */
public class DefaultEasyExtensionService implements EasyExtensionService {

    /**
     * The logger constant for {@link DefaultEasyExtensionService}
     */
    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyExtensionService.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String REPO_CODE = "repoCode";

    private static final String EXTENSION_ID = "extensionId";

    /**
     * The instance of {@link GenericDao} for {@link EasyExtensionModel}
     */
    private EasyExtensionDao easyExtensionGenericDao;

    /**
     * The instance of {@link GenericDao} for {@link EasyRepositoryModel}
     */
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    /**
     * The instance of {@link Converter} for converting {@link EasyExtensionModel} to {@link EasyExtension}
     */
    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    private ModelService modelService;

    @Override
    public EasyExtension getExtensionByRepositoryCodeAndExtensionId(String repoCode, String extensionId) {
        validateParameterNotNullStandardMessage(REPO_CODE, repoCode);
        validateParameterNotNullStandardMessage(EXTENSION_ID, extensionId);
        return extensionModelToEntityConverter.convert(this.getExtensionForRepositoryCodeAndExtensionId(repoCode, extensionId));
    }

    @Override
    public EasyExtensionModel getExtensionForRepositoryCodeAndExtensionId(String repoCode, String extensionId) {
        validateParameterNotNullStandardMessage(REPO_CODE, repoCode);
        validateParameterNotNullStandardMessage(EXTENSION_ID, extensionId);
        LOG.debug("Retrieving easy extension by repository code '{}' and extension id '{}' ", repoCode, extensionId);
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, repoCode));
        ServicesUtil.validateIfSingleResult(repositories, String.format("No repository found with code '%s'",
                repoCode), String.format("Multiple repositories found with code '%s'", repoCode));
        Map<String, Object> parameters = new HashMap<>();
        parameters.put(EasyExtensionModel.REPOSITORY, repositories.getFirst());
        parameters.put(EasyExtensionModel.ID, extensionId);
        List<EasyExtensionModel> extensions = easyExtensionGenericDao.find(parameters);
        ServicesUtil.validateIfSingleResult(extensions, String.format("No easy extension found with id '%s' in " +
                "repository '%s'", extensionId, repoCode), String.format("Multiple extensions found with code" +
                "'%s' in repository '%s'", extensionId, repoCode));
        LOG.debug("Found '{}' extensions for repository code '{}' and extension id '{}' ", extensions.size(), repoCode, extensionId);
        return extensions.getFirst();
    }

    @Override
    public List<EasyExtensionModel> getInstalledExtensions() {
        LOG.debug("Retrieving installed easy extension.");

        List<EasyExtensionModel> extensions = easyExtensionGenericDao.find(Map.of(EasyExtensionModel.INSTALLED,
                Boolean.TRUE), SortParameters.singletonAscending(EasyExtensionModel.PRIORITY));
        LOG.debug("Found '{}' installed easy extension.", CollectionUtils.isEmpty(extensions) ? 0 : extensions.size());

        return sortByEasyDependencies(extensions);
    }

    /**
     * Reorders the priority-sorted installed extensions so that every extension is preceded by the EASY
     * extensions it declares as dependencies (via {@link EasyExtensionModel#getRequires()} for
     * {@link ExtensionDependencyType#EASY}). The relative priority order is preserved between extensions
     * that have no dependency relation (stable topological sort).
     * <p>
     * This guarantees, for example, that a dependency such as {@code com.sap.cx.boosters.easy:coin-api}
     * is always loaded before an extension that requires it (e.g. {@code metamask}), regardless of the
     * configured priorities.
     *
     * @param extensions the installed extensions already sorted ascending by priority
     * @return the extensions ordered so that dependencies precede their dependents
     */
    protected List<EasyExtensionModel> sortByEasyDependencies(List<EasyExtensionModel> extensions) {
        if (CollectionUtils.size(extensions) < 2) {
            return extensions;
        }

        // Index the installed extensions by their full "groupId:id" key and by their plain "id" so that
        // dependencies declared in either form can be resolved.
        Map<String, EasyExtensionModel> byFullKey = new LinkedHashMap<>();
        Map<String, EasyExtensionModel> byId = new LinkedHashMap<>();
        for (EasyExtensionModel extension : extensions) {
            byFullKey.put(fullKey(extension), extension);
            byId.putIfAbsent(extension.getId(), extension);
        }

        List<EasyExtensionModel> ordered = new ArrayList<>(extensions.size());
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (EasyExtensionModel extension : extensions) {
            visitEasyDependencies(extension, byFullKey, byId, visited, visiting, ordered);
        }
        return ordered;
    }

    private void visitEasyDependencies(EasyExtensionModel extension, Map<String, EasyExtensionModel> byFullKey,
            Map<String, EasyExtensionModel> byId, Set<String> visited, Set<String> visiting,
            List<EasyExtensionModel> ordered) {
        String key = fullKey(extension);
        if (visited.contains(key)) {
            return;
        }
        if (!visiting.add(key)) {
            // A cyclic dependency was detected. Skip the cyclic edge so startup can proceed; the extension
            // will still be added once the current recursion unwinds.
            LOG.warn("Cyclic easy extension dependency detected involving '{}'. Ignoring cyclic edge to preserve startup ordering.", key);
            return;
        }

        Map<ExtensionDependencyType, Set<String>> requires = extension.getRequires();
        if (MapUtils.isNotEmpty(requires) && CollectionUtils.isNotEmpty(requires.get(ExtensionDependencyType.EASY))) {
            for (String requiredExtension : requires.get(ExtensionDependencyType.EASY)) {
                EasyExtensionModel dependency = resolveDependency(requiredExtension, byFullKey, byId);
                if (dependency != null) {
                    visitEasyDependencies(dependency, byFullKey, byId, visited, visiting, ordered);
                } else {
                    LOG.warn("Easy extension '{}' declares dependency on '{}' which is not among the installed extensions.", key, requiredExtension);
                }
            }
        }

        visiting.remove(key);
        if (visited.add(key)) {
            ordered.add(extension);
        }
    }

    private EasyExtensionModel resolveDependency(String requiredExtension, Map<String, EasyExtensionModel> byFullKey,
            Map<String, EasyExtensionModel> byId) {
        if (requiredExtension == null) {
            return null;
        }
        if (requiredExtension.contains(":")) {
            return byFullKey.get(requiredExtension);
        }
        return byId.get(requiredExtension);
    }

    private String fullKey(EasyExtensionModel extension) {
        return extension.getGroupId() + ":" + extension.getId();
    }

    @Override
    public void saveExtensionConfiguration(EasyExtensionModel extension, Map<String, Object> configuration) throws EasyCoreException {
        if (configuration != null) {
            String jsonConfiguration;
            try {
                jsonConfiguration = OBJECT_MAPPER.writeValueAsString(configuration);
            } catch (JsonProcessingException e) {
                throw new EasyCoreException("Invalid JSON configuration");
            }

            extension.setConfiguration(jsonConfiguration);
            modelService.save(extension);
            modelService.refresh(extension);
        }
    }

    /**
     * Sets easy extension dao.
     *
     * @param easyExtensionGenericDao the easy extension generic dao
     */
    public void setEasyExtensionGenericDao(EasyExtensionDao easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }

    /**
     * Sets extension model to entity converter.
     *
     * @param extensionModelToEntityConverter the extension model to entity converter
     */
    public void setExtensionModelToEntityConverter(Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter) {
        this.extensionModelToEntityConverter = extensionModelToEntityConverter;
    }

    /**
     * Sets repository generic dao.
     *
     * @param repositoryGenericDao the repository generic dao
     */
    public void setRepositoryGenericDao(GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

}
