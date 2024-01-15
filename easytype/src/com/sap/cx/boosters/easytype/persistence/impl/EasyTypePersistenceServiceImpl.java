/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.model.EasyTypeInstallationModel;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.dao.EasyTypeInstallationDAO;
import de.hybris.platform.core.ItemDeployment;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.persistence.property.DBPersistenceManager;
import de.hybris.platform.persistence.property.PersistenceManager;
import de.hybris.platform.persistence.property.internal.LoadDeploymentInfoResult;
import de.hybris.platform.persistence.property.loader.BatchTypeInfoMapLoader;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

import static org.springframework.util.ReflectionUtils.findField;

/**
 * The type Easy type persistence service.
 */
public class EasyTypePersistenceServiceImpl implements EasyTypePersistenceService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyTypePersistenceServiceImpl.class);

    private TypeService typeService;

    private CacheRegion typesystemCacheRegion;

    private ModelService modelService;

    private ConfigurationService configurationService;

    private EasyTypeInstallationDAO easyTypeInstallationDAO;

    private LoadDeploymentInfoResult getLoadDeploymentInfoResult() {
        final Tenant tenant = Registry.getCurrentTenant();
        final BatchTypeInfoMapLoader loader = new BatchTypeInfoMapLoader(tenant);
        loader.loadAllTypes();

        return loader.getLoadDeploymentInfoResult();

    }

    @Override
    public void updatePersistenceInfo(String typeCode, Integer deploymentTypeCode) {
        updatePersistenceInfoInternal(typeCode, deploymentTypeCode, true);
    }

    /**
     * Update persistence info internal.
     *
     * @param typeCode           the type code
     * @param deploymentTypeCode the deployment type code
     * @param retryOnFailure     the retry on failure
     */
    public void updatePersistenceInfoInternal(String typeCode, Integer deploymentTypeCode, boolean retryOnFailure) {
        try {
            var loadDeploymentInfoResult = getLoadDeploymentInfoResult();
            final Map<String, ItemDeployment> deploymentInfos = loadDeploymentInfoResult.getDeploymentInfos();
            final Map<Integer, String> typeCode2JndiMappings = loadDeploymentInfoResult.getTypeCode2JndiMappings();

            LOG.debug("deploymentInfos keys : {}", deploymentInfos.keySet());
            LOG.debug("typeCode2JndiMappings keys : {}", typeCode2JndiMappings.keySet());

            final PersistenceManager persistenceManager = Registry.getPersistenceManager();

            var field = findField(DBPersistenceManager.class, "typeCode2JndiMappings");
            String deploymentInfoKey = null;
            if (null != field) {
                makeAccessible(field);
                if (typeCode2JndiMappings.containsKey(deploymentTypeCode)) {
                    field.set(persistenceManager, typeCode2JndiMappings); //NOSONAR
                    deploymentInfoKey = typeCode2JndiMappings.get(deploymentTypeCode);
                    LOG.debug("deploymentInfoKey for deploymentTypeCode: {} ia: {}", deploymentTypeCode, deploymentInfoKey);
                }
            }

            field = findField(DBPersistenceManager.class, "deploymentInfos");
            if (null != field) {
                makeAccessible(field);
                Map<String, ItemDeployment> deploymentInfosExisting = (Map<String, ItemDeployment>) field.get(persistenceManager); //NOSONAR
                if (null != deploymentInfoKey && deploymentInfos.containsKey(deploymentInfoKey)) {
                    deploymentInfosExisting.put(deploymentInfoKey, deploymentInfos.get(deploymentInfoKey));
                    Map<String, ItemDeployment> updatedDeploymentInfos =
                            (Map<String, ItemDeployment>) field.get(persistenceManager); //NOSONAR
                    LOG.debug("Deployment info for deploymentInfoKey: {} ia: {}", deploymentInfoKey,
                            updatedDeploymentInfos.get(deploymentInfoKey));
                }
            }

            typesystemCacheRegion.clearCache();
            clearComposedType(typeCode);
            updateLastDeployedTypeCode(deploymentTypeCode);

        } catch (Exception exception) {
            if (retryOnFailure) {
                // Retry again once before failure
                updatePersistenceInfoInternal(typeCode, deploymentTypeCode, false);
            } else {
                LOG.error("Cannot update deployment info...", exception);
            }

        }
    }

    @Override
    public String getItemJNDIName(String typeCode) {
        return String.format("%s.%s_%s", EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE,
                EasytypeConstants.EXTENSIONNAME, typeCode);
    }

    @Override
    public Integer getDeploymentTypeCode(String typeCode) {
        final LoadDeploymentInfoResult loadDeploymentInfoResult = getLoadDeploymentInfoResult();
        final Map<String, ItemDeployment> deploymentInfos = loadDeploymentInfoResult.getDeploymentInfos();
        final String itemJNDIName = getItemJNDIName(typeCode);
        final Integer deploymentTypeCode;
        if (deploymentInfos.containsKey(itemJNDIName)) {
            // Get deployment type code from deployments
            final ItemDeployment itemDeployment = deploymentInfos.get(itemJNDIName);
            deploymentTypeCode = Integer.valueOf(itemDeployment.getTypeCode());
        } else {
            // Calculate deployment type code...
            final Optional<EasyTypeInstallationModel> easyTypeInstallation = easyTypeInstallationDAO.getEasyTypeInstallation();
            final Integer maximumDeployedTypeCode = getMaximumDeployedTypeCode(loadDeploymentInfoResult);

            if (easyTypeInstallation.isPresent()) {
                final Integer lastEasyDeploymentTypeCode = easyTypeInstallation.get().getLastDeployedTypeCode();
                if (lastEasyDeploymentTypeCode >= maximumDeployedTypeCode) {
                    // last easy deployment type code exceeds maximum deployment : last + increment
                    deploymentTypeCode = lastEasyDeploymentTypeCode + getDeploymentTypeCodeIncrement();
                } else {
                    // last easy deployment type code is below maximum deployment : max + offset
                    deploymentTypeCode = maximumDeployedTypeCode + getDeploymentTypeCodeOffset();
                }
            } else {
                // no easy deployment : max + offset
                deploymentTypeCode = maximumDeployedTypeCode + getDeploymentTypeCodeOffset();
            }
        }
        return deploymentTypeCode;
    }

    protected void updateLastDeployedTypeCode(Integer lastDeploymentTypeCode) {
        final EasyTypeInstallationModel easyTypeInstallation = easyTypeInstallationDAO.getEasyTypeInstallation() //
                .orElseGet(() -> modelService.create(EasyTypeInstallationModel.class));

        easyTypeInstallation.setLastDeployedTypeCode(Math.max(lastDeploymentTypeCode,
                easyTypeInstallation.getLastDeployedTypeCode() != null ?
                        easyTypeInstallation.getLastDeployedTypeCode().intValue() : 0));

        modelService.save(easyTypeInstallation);
    }

    protected Integer getMaximumDeployedTypeCode(LoadDeploymentInfoResult loadDeploymentInfoResult) {
        final Map<Integer, String> typeCode2JndiMappings = loadDeploymentInfoResult.getTypeCode2JndiMappings();
        return Collections.max(typeCode2JndiMappings.keySet());
    }

    protected Integer getDeploymentTypeCodeIncrement() {
        return configurationService.getConfiguration().getInteger(EasytypeConstants.DEPLOYMENT_TYPECODE_INCREMENT, 1);
    }

    protected Integer getDeploymentTypeCodeOffset() {
        return configurationService.getConfiguration().getInteger(EasytypeConstants.DEPLOYMENT_TYPECODE_OFFSET, 1000);
    }

    @Override
    public void clearComposedType(String typeCode) {
        Registry.getPersistenceManager().clearComposedType(typeService.getTypeForCode(typeCode).getPk(), typeCode);
    }

    /**
     * Make accessible.
     *
     * @param field the field
     */
    public static void makeAccessible(Field field) {
        if ((!Modifier.isPublic(field.getModifiers()) || !Modifier.isPublic(field.getDeclaringClass().getModifiers()) || Modifier.isFinal(field.getModifiers())) && !field.isAccessible()) { //NOSONAR
            field.setAccessible(true); //NOSONAR
        }

    }

    /**
     * Sets type service.
     *
     * @param typeService the type service
     */
    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    /**
     * Sets typesystem cache region.
     *
     * @param typesystemCacheRegion the typesystem cache region
     */
    public void setTypesystemCacheRegion(CacheRegion typesystemCacheRegion) {
        this.typesystemCacheRegion = typesystemCacheRegion;
    }

    /**
     * Sets easyTypeInstallationDAO.
     *
     * @param easyTypeInstallationDAO easyTypeInstallationDAO
     */
    public void setEasyTypeInstallationDAO(EasyTypeInstallationDAO easyTypeInstallationDAO) {
        this.easyTypeInstallationDAO = easyTypeInstallationDAO;
    }

    /**
     * Sets modelService.
     *
     * @param modelService modelService
     */
    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    /**
     * Sets configurationService.
     *
     * @param configurationService configurationService
     */
    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}
