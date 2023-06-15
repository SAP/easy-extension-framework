/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence.impl;

import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import de.hybris.platform.core.ItemDeployment;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.persistence.property.DBPersistenceManager;
import de.hybris.platform.persistence.property.PersistenceManager;
import de.hybris.platform.persistence.property.internal.LoadDeploymentInfoResult;
import de.hybris.platform.persistence.property.loader.BatchTypeInfoMapLoader;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.servicelayer.type.TypeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;

import static org.springframework.util.ReflectionUtils.findField;

/**
 * The type Easy type persistence service.
 */
public class EasyTypePersistenceServiceImpl implements EasyTypePersistenceService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyTypePersistenceServiceImpl.class);

    private TypeService typeService;

    private CacheRegion typesystemCacheRegion;

    private LoadDeploymentInfoResult getLoadDeploymentInfoResult() {
        final Tenant tenant = Registry.getCurrentTenant();
        final BatchTypeInfoMapLoader loader = new BatchTypeInfoMapLoader(tenant);
        loader.loadAllTypes();

        return loader.getLoadDeploymentInfoResult();

    }

    @Override
    public void updatePersistenceInfo(String typeCode, int deploymentCode) {
        updatePersistenceInfoInternal(typeCode, deploymentCode, true);
    }

    /**
     * Update persistence info internal.
     *
     * @param typeCode       the type code
     * @param deploymentCode the deployment code
     * @param retryOnFailure the retry on failure
     */
    public void updatePersistenceInfoInternal(String typeCode, int deploymentCode, boolean retryOnFailure) {
        try {
            var loadDeploymentInfoResult = getLoadDeploymentInfoResult();
            Map<String, ItemDeployment> deploymentInfos = loadDeploymentInfoResult.getDeploymentInfos();
            Map<Integer, String> typeCode2JndiMappings = loadDeploymentInfoResult.getTypeCode2JndiMappings();

            LOG.debug("deploymentInfos keys : {}", deploymentInfos.keySet());
            LOG.debug("typeCode2JndiMappings keys : {}", typeCode2JndiMappings.keySet());

            PersistenceManager persistenceManager = Registry.getPersistenceManager();


            var field = findField(DBPersistenceManager.class, "typeCode2JndiMappings");
            String deploymentInfoKey = null;
            if (null != field) {
                makeAccessible(field);
                if (typeCode2JndiMappings.containsKey(deploymentCode)) {
                    field.set(persistenceManager, typeCode2JndiMappings); //NOSONAR
                    deploymentInfoKey = typeCode2JndiMappings.get(deploymentCode);
                    LOG.debug("deploymentInfoKey for deploymentCode: {} ia: {}", deploymentCode, deploymentInfoKey);
                }
            }

            field = findField(DBPersistenceManager.class, "deploymentInfos");
            if (null != field) {
                makeAccessible(field);
                Map<String, ItemDeployment> deploymentInfosExisting = (Map<String, ItemDeployment>) field.get(persistenceManager); //NOSONAR
                if (null != deploymentInfoKey && deploymentInfos.containsKey(deploymentInfoKey)) {
                    deploymentInfosExisting.put(deploymentInfoKey, deploymentInfos.get(deploymentInfoKey));
                    Map<String, ItemDeployment> updatedDeploymentInfos =
                            (Map<String, ItemDeployment>) field.get(Registry.getPersistenceManager()); //NOSONAR
                    LOG.debug("Deployment info for deploymentInfoKey: {} ia: {}", deploymentInfoKey,
                            updatedDeploymentInfos.get(deploymentInfoKey));
                }
            }

            typesystemCacheRegion.clearCache();
            clearComposedType(typeCode);

        } catch (Exception exception) {
            if (retryOnFailure) {
                // Retry again once before failure
                updatePersistenceInfoInternal(typeCode, deploymentCode, false);
            } else {
                LOG.error("Cannot update deployment info...", exception);
            }

        }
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
}
