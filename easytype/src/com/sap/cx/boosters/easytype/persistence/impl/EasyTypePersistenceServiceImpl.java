/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence.impl;

import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import de.hybris.bootstrap.typesystem.YTypeSystem;
import de.hybris.bootstrap.typesystem.YTypeSystemLoader;
import de.hybris.platform.constants.CoreConstants;
import de.hybris.platform.core.DeploymentImpl;
import de.hybris.platform.core.ItemDeployment;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.persistence.property.DBPersistenceManager;
import de.hybris.platform.persistence.property.PersistenceManager;
import de.hybris.platform.persistence.property.TypeInfoMap;
import de.hybris.platform.persistence.property.internal.LoadDeploymentInfoResult;
import de.hybris.platform.persistence.property.loader.BatchTypeInfoMapLoader;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.servicelayer.type.TypeService;
import de.hybris.platform.util.typesystem.ParsedDeployments;
import de.hybris.platform.util.typesystem.YDeploymentJDBC;
import org.apache.commons.collections.FastHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.context.ContextLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.util.ReflectionUtils.findField;
import static org.springframework.util.ReflectionUtils.makeAccessible;

public class EasyTypePersistenceServiceImpl implements EasyTypePersistenceService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyTypePersistenceServiceImpl.class);

    private TypeService typeService;

    private CacheRegion typesystemCacheRegion;

    private LoadDeploymentInfoResult getLoadDeploymentInfoResult() {
        final Tenant tenant = Registry.getCurrentTenant();
        final BatchTypeInfoMapLoader loader = new BatchTypeInfoMapLoader(tenant);
        final List<TypeInfoMap> typeInfoMaps = loader.loadAllTypes();

        return loader.getLoadDeploymentInfoResult();

    }

    @Override
    public void updatePersistenceInfo(String typeCode, int deploymentCode) {
        var loadDeploymentInfoResult = getLoadDeploymentInfoResult();
        Map<String, ItemDeployment> deploymentInfos = loadDeploymentInfoResult.getDeploymentInfos();
        Map<Integer, String> typeCode2JndiMappings = loadDeploymentInfoResult.getTypeCode2JndiMappings();

        LOG.info("deploymentInfos keys : {}", deploymentInfos.keySet());
        LOG.info("typeCode2JndiMappings keys : {}", typeCode2JndiMappings.keySet());

        PersistenceManager persistenceManager = Registry.getPersistenceManager();

        try {
            var field = findField(DBPersistenceManager.class, "typeCode2JndiMappings");
            String deploymentInfoKey=null;
            if (null != field) {
                makeAccessible(field);
                if(typeCode2JndiMappings.containsKey(deploymentCode)) {
                    deploymentInfoKey = typeCode2JndiMappings.get(deploymentCode);
                    field.set(persistenceManager, typeCode2JndiMappings);
                }
            }

            field = findField(DBPersistenceManager.class, "deploymentInfos");
            if (null != field) {
                makeAccessible(field);
                Map<String, ItemDeployment>  deploymentInfosExisting = (Map<String, ItemDeployment>) field.get(persistenceManager);
                if(null!= deploymentInfoKey && deploymentInfos.containsKey(deploymentInfoKey)){
                    deploymentInfosExisting.put(deploymentInfoKey, deploymentInfos.get(deploymentInfoKey));
                }
            }

            typesystemCacheRegion.clearCache();
            clearComposedType(typeCode);

        } catch (Exception exception) {
            LOG.error("Cannot update deployment info...", exception);
        }
    }


    @Override
    public void clearComposedType(String typeCode){
        Registry.getPersistenceManager().clearComposedType(typeService.getTypeForCode(typeCode).getPk(), typeCode);
    }

    public static void makeAccessible(Field field) {
        if ((!Modifier.isPublic(field.getModifiers()) || !Modifier.isPublic(field.getDeclaringClass().getModifiers()) || Modifier.isFinal(field.getModifiers())) && !field.isAccessible()) {
            field.setAccessible(true);
        }

    }

    private LoadDeploymentInfoResult loadItemDeployments(final DeploymentImpl infos, final Tenant tenant){
        final Map<String, ItemDeployment> deploymentInfos = new LinkedHashMap<>(1000);
        final Map<Integer, String> typeCode2JndiMappings = new HashMap<>(500);
        final Map<String, String> javaDefMapping = infos.getJavaTypeMapping(tenant.getDataSource().getDatabaseName());

        for (final String beanName : infos.getBeanIDs())
        {
            try
            {
                final ItemDeployment depl = infos.getItemDeployment(beanName);
                // register by bean name
                deploymentInfos.put(beanName, depl);

                LOG.debug("loading deployment '{}', tc = {}", beanName, depl.getTypeCode());
                // register jndi - typecode - mapping
                if (depl.getTypeCode() > 0)
                {
                    typeCode2JndiMappings.put(depl.getTypeCode(), beanName);
                }
            }
            catch (final Exception e)
            {
                LOG.error("********************************************");
                LOG.error("error getting itemdeployment for: {} - will continue without this deployment.", beanName);
                LOG.error("stack trace following: ", e);
                LOG.error("********************************************");
            }
        }
        return new LoadDeploymentInfoResult(deploymentInfos, Collections.unmodifiableMap(typeCode2JndiMappings),
                Collections.unmodifiableMap(javaDefMapping));
    }


    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    public void setTypesystemCacheRegion(CacheRegion typesystemCacheRegion) {
        this.typesystemCacheRegion = typesystemCacheRegion;
    }
}
