/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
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
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
        parameters.put(EasyExtensionModel.REPOSITORY, repositories.get(0));
        parameters.put(EasyExtensionModel.ID, extensionId);
        List<EasyExtensionModel> extensions = easyExtensionGenericDao.find(parameters);
        ServicesUtil.validateIfSingleResult(extensions, String.format("No easy extension found with id '%s' in " +
                "repository '%s'", extensionId, repoCode), String.format("Multiple extensions found with code" +
                "'%s' in repository '%s'", extensionId, repoCode));
        LOG.debug("Found '{}' extensions for repository code '{}' and extension id '{}' ", extensions.size(), repoCode, extensionId);
        return extensions.get(0);
    }

    @Override
    public List<EasyExtensionModel> getInstalledExtensions() {
        LOG.debug("Retrieving installed easy extension.");

        List<EasyExtensionModel> extensions = easyExtensionGenericDao.find(Map.of(EasyExtensionModel.INSTALLED,
                Boolean.TRUE), SortParameters.singletonAscending(EasyExtensionModel.PRIORITY));
        LOG.debug("Found '{}' installed easy extension.", CollectionUtils.isEmpty(extensions) ? 0 : extensions.size());

        return extensions;
    }
    @Override
    public void saveExtensionConfiguration(EasyExtensionModel extension, Map configuration) throws EasyCoreException {
        if (configuration!=null) {
            ObjectMapper objectMapper = new ObjectMapper();
            String jsonConfiguration;
            try {
                jsonConfiguration = objectMapper.writeValueAsString(configuration);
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
     * Gets easy extension dao.
     *
     * @return the easy extension generic dao
     */
    public EasyExtensionDao getEasyExtensionGenericDao() {
        return easyExtensionGenericDao;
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
