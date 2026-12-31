/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence.impl;

import static org.springframework.util.ReflectionUtils.findField;

import com.sap.cx.boosters.easytype.event.EasyClearComposedTypeEvent;
import de.hybris.platform.cache.Cache;
import de.hybris.platform.cache.InvalidationManager;
import de.hybris.platform.cache.InvalidationTopic;
import de.hybris.platform.core.ItemDeployment;
import de.hybris.platform.core.PK;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.persistence.hjmp.HJMPFindInvalidationListener;
import de.hybris.platform.persistence.property.DBPersistenceManager;
import de.hybris.platform.persistence.property.PersistenceManager;
import de.hybris.platform.persistence.property.internal.LoadDeploymentInfoResult;
import de.hybris.platform.persistence.property.loader.BatchTypeInfoMapLoader;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.model.EasyTypeInstallationModel;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.dao.EasyTypeInstallationDAO;


/**
 * The type Easy type persistence service.
 */
public class EasyTypePersistenceServiceImpl implements EasyTypePersistenceService
{

	private static final Logger LOG = LoggerFactory.getLogger(EasyTypePersistenceServiceImpl.class);

	private TypeService typeService;

	private CacheRegion typesystemCacheRegion;

	private ModelService modelService;

	private ConfigurationService configurationService;

	private EasyTypeInstallationDAO easyTypeInstallationDAO;

	private EventService eventService;

	private Tenant tenant;

	protected LoadDeploymentInfoResult getLoadDeploymentInfoResult()
	{
		final BatchTypeInfoMapLoader loader = new BatchTypeInfoMapLoader(getTenant());
		loader.loadAllTypes();

		return loader.getLoadDeploymentInfoResult();

	}

	@Override
	public void updatePersistenceInfo(String typeCode, Short deploymentTypeCode)
	{
		updatePersistenceInfoInternal(typeCode, deploymentTypeCode, true);
	}

	@Override
	public Map<Integer, String> getUsedTypeCodes()
	{
		return getLoadDeploymentInfoResult().getTypeCode2JndiMappings();
	}

	@Override
	public boolean isTableKnown(String typeCode)
	{
		return Registry.getPersistenceManager().getPersistenceInfo(typeCode).getItemTableName() != null;
	}

	/**
	 * Update persistence info internal.
	 *
	 * @param typeCode           the type code
	 * @param deploymentTypeCode the deployment type code
	 * @param retryOnFailure     the retry on failure
	 */
	public void updatePersistenceInfoInternal(String typeCode, Short deploymentTypeCode, boolean retryOnFailure)
	{
		try
		{
			var loadDeploymentInfoResult = getLoadDeploymentInfoResult();
			final Map<String, ItemDeployment> deploymentInfos = loadDeploymentInfoResult.getDeploymentInfos();
			final Map<Integer, String> typeCode2JndiMappings = loadDeploymentInfoResult.getTypeCode2JndiMappings();

			LOG.debug("deploymentInfos keys : {}", deploymentInfos.keySet());
			LOG.debug("typeCode2JndiMappings keys : {}", typeCode2JndiMappings.keySet());

			final PersistenceManager persistenceManager = Registry.getPersistenceManager();

			var field = findField(DBPersistenceManager.class, "typeCode2JndiMappings");
			String deploymentInfoKey = null;
			if (null != field)
			{
				makeAccessible(field);
				final Integer deploymentTypeCodeAsInt = Integer.valueOf(deploymentTypeCode);
				if (typeCode2JndiMappings.containsKey(deploymentTypeCodeAsInt))
				{
					field.set(persistenceManager, typeCode2JndiMappings); //NOSONAR
					deploymentInfoKey = typeCode2JndiMappings.get(deploymentTypeCodeAsInt);
					LOG.debug("deploymentInfoKey for deploymentTypeCode: {} ia: {}", deploymentTypeCode, deploymentInfoKey);
				}
			}

			field = findField(DBPersistenceManager.class, "deploymentInfos");
			if (null != field)
			{
				makeAccessible(field);
				Map<String, ItemDeployment> deploymentInfosExisting = (Map<String, ItemDeployment>) field.get(
						persistenceManager); //NOSONAR
				if (null != deploymentInfoKey && deploymentInfos.containsKey(deploymentInfoKey))
				{
					deploymentInfosExisting.put(deploymentInfoKey, deploymentInfos.get(deploymentInfoKey));
					Map<String, ItemDeployment> updatedDeploymentInfos = (Map<String, ItemDeployment>) field.get(
							persistenceManager); //NOSONAR
					LOG.debug("Deployment info for deploymentInfoKey: {} ia: {}", deploymentInfoKey,
							updatedDeploymentInfos.get(deploymentInfoKey));
				}
			}

			typesystemCacheRegion.clearCache();
			clearComposedType(typeCode);
			registerEntityCacheInvalidationTopic(deploymentTypeCode);
			updateLastDeployedTypeCode(deploymentTypeCode);

		}
		catch (Exception exception)
		{
			if (retryOnFailure)
			{
				// Retry again once before failure
				updatePersistenceInfoInternal(typeCode, deploymentTypeCode, false);
			}
			else
			{
				LOG.error("Cannot update deployment info...", exception);
			}

		}
	}

	@Override
	public String getItemJNDIName(String typeCode)
	{
		return String.format("%s.%s_%s", EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE, EasytypeConstants.EXTENSIONNAME, typeCode);
	}

	@Override
	public String getRelationJNDIName(String typeCode)
	{
		return String.format("%s.%s_%s", EasytypeConstants.LINK_PERSISTENCE_PACKAGE, EasytypeConstants.EXTENSIONNAME, typeCode);
	}

	@Override
	public short getDeploymentTypeCode(String easyTypeCode)
	{
		final LoadDeploymentInfoResult loadDeploymentInfoResult = getLoadDeploymentInfoResult();
		final Map<String, ItemDeployment> deploymentInfos = loadDeploymentInfoResult.getDeploymentInfos();
		final String itemJNDIName = getItemJNDIName(easyTypeCode);
		final int deploymentTypeCode;
		if (deploymentInfos.containsKey(itemJNDIName))
		{
			// Get deployment type code from deployments
			final ItemDeployment itemDeployment = deploymentInfos.get(itemJNDIName);

			deploymentTypeCode = itemDeployment.getTypeCode();
		}
		else
		{
			// Calculate deployment type code...
			final short lastEasyDeploymentTypeCode = getLastEasyDeploymentTypeCode();

			deploymentTypeCode = lastEasyDeploymentTypeCode + 1;

			checkDeploymentTypeCode(deploymentTypeCode, loadDeploymentInfoResult);
		}
		return (short) deploymentTypeCode;
	}

	protected short getLastEasyDeploymentTypeCode()
	{
		final int lastEasyDeploymentTypeCode;
		final Optional<EasyTypeInstallationModel> easyTypeInstallation = easyTypeInstallationDAO.getEasyTypeInstallation();
		if (easyTypeInstallation.isPresent())
		{
			lastEasyDeploymentTypeCode = easyTypeInstallation.get().getLastDeployedTypeCode();
		}
		else
		{
			lastEasyDeploymentTypeCode = getDeploymentTypeCodeMin() - 1;
		}
		return (short) lastEasyDeploymentTypeCode;
	}

	protected void checkDeploymentTypeCode(final Integer deploymentTypeCode,
			final LoadDeploymentInfoResult loadDeploymentInfoResult)
	{
		final short minDeployedTypeCode = getDeploymentTypeCodeMin();
		final short maxDeployedTypeCode = getDeploymentTypeCodeMax();
		if (deploymentTypeCode < minDeployedTypeCode || deploymentTypeCode > maxDeployedTypeCode)
		{
			throw new IllegalStateException(
					String.format("Computed easy deployment type code '%s' does fit into range [%s, %s]", deploymentTypeCode,
							minDeployedTypeCode, maxDeployedTypeCode));
		}
		final Map<Integer, String> typeCode2JndiMappings = loadDeploymentInfoResult.getTypeCode2JndiMappings();
		if (typeCode2JndiMappings.containsKey(deploymentTypeCode))
		{
			throw new IllegalStateException(
					String.format("Computed easy deployment type '%d' is already used by '%s'", deploymentTypeCode,
							typeCode2JndiMappings.get(deploymentTypeCode)));
		}
	}

	protected void updateLastDeployedTypeCode(short lastDeploymentTypeCode)
	{
		final EasyTypeInstallationModel easyTypeInstallation = easyTypeInstallationDAO.getEasyTypeInstallation() //
				.orElseGet(() -> modelService.create(EasyTypeInstallationModel.class));

		easyTypeInstallation.setLastDeployedTypeCode((short) Math.max(lastDeploymentTypeCode,
				easyTypeInstallation.getLastDeployedTypeCode() != null ? easyTypeInstallation.getLastDeployedTypeCode() : 0));

		modelService.save(easyTypeInstallation);
	}

	protected short getDeploymentTypeCodeMax()
	{
		return configurationService.getConfiguration().getShort(EasytypeConstants.DEPLOYMENT_TYPECODE_MAX, (short) 15000);
	}

	protected short getDeploymentTypeCodeMin()
	{
		return configurationService.getConfiguration().getShort(EasytypeConstants.DEPLOYMENT_TYPECODE_MIN, (short) 14000);
	}

	/**
	 * Registers the HJMP entity-cache invalidation topic for the given deployment typeCode so that
	 * entity-cache entries for items of this new EasyType are properly invalidated after a save.
	 * Without this, the platform logs: "got no topic for local invalidation Invalidation[[hjmp,entity,<typeCode>,<pk>]]"
	 * and stale cache entries are never evicted until a server restart (issue #338).
	 */
	protected void registerEntityCacheInvalidationTopic(final short deploymentTypeCode)
	{
		final String typeCodeStr = String.valueOf(deploymentTypeCode);
		try
		{
			final InvalidationManager invalidationManager = getTenant().getInvalidationManager();
			final InvalidationTopic entityTopic = invalidationManager.getOrCreateInvalidationTopic(
					new String[]{ Cache.CACHEKEY_HJMP, Cache.CACHEKEY_ENTITY, typeCodeStr });
			entityTopic.addInvalidationListener(new HJMPFindInvalidationListener(typeCodeStr));
			LOG.info("Registered entity cache invalidation topic for EasyType deployment typeCode {}", deploymentTypeCode);
		}
		catch (final Exception e)
		{
			LOG.warn("Could not register entity cache invalidation topic for deployment typeCode {}; cache invalidation may not work until restart.", deploymentTypeCode, e);
		}
	}

	@Override
	public void clearComposedType(String typeCode)
	{
		clearComposedTypeOnThisNode(typeCode);
		var event = new EasyClearComposedTypeEvent();
		event.setLocalNodeOnly(false);
		event.setTypeCode(typeCode);
		this.eventService.publishEvent(event);
	}

	@Override
	public void clearComposedTypeOnThisNode(final String typeCode)
	{
		final TypeModel type = typeService.getTypeForCode(typeCode);
		reloadPersistenceInfo(type.getPk(), typeCode);
		// A sub type knows its inherited columns itself
		if (type instanceof final ComposedTypeModel composedType)
		{
			composedType.getAllSubTypes().forEach(subType -> reloadPersistenceInfo(subType.getPk(), subType.getCode()));
		}
	}

	/**
	 * A type only knows those of its sub types whose information is loaded. If all of them were only cleared, a search for
	 * the type that is already translated would find no table and fail until something else loads a sub type.
	 */
	protected void reloadPersistenceInfo(final PK pk, final String typeCode)
	{
		final PersistenceManager persistenceManager = getPersistenceManager();
		persistenceManager.clearComposedType(pk, typeCode);
		persistenceManager.getPersistenceInfo(pk);
	}

	protected PersistenceManager getPersistenceManager()
	{
		return Registry.getPersistenceManager();
	}

	/**
	 * Make accessible.
	 *
	 * @param field the field
	 */
	public static void makeAccessible(Field field)
	{
		if ((!Modifier.isPublic(field.getModifiers()) || !Modifier.isPublic(field.getDeclaringClass().getModifiers())
				|| Modifier.isFinal(field.getModifiers())) && !field.isAccessible()) //NOSONAR
		{
			field.setAccessible(true); //NOSONAR
		}

	}

	/**
	 * Sets type service.
	 *
	 * @param typeService the type service
	 */
	public void setTypeService(TypeService typeService)
	{
		this.typeService = typeService;
	}

	/**
	 * Sets typesystem cache region.
	 *
	 * @param typesystemCacheRegion the typesystem cache region
	 */
	public void setTypesystemCacheRegion(CacheRegion typesystemCacheRegion)
	{
		this.typesystemCacheRegion = typesystemCacheRegion;
	}

	/**
	 * Sets easyTypeInstallationDAO.
	 *
	 * @param easyTypeInstallationDAO easyTypeInstallationDAO
	 */
	public void setEasyTypeInstallationDAO(EasyTypeInstallationDAO easyTypeInstallationDAO)
	{
		this.easyTypeInstallationDAO = easyTypeInstallationDAO;
	}

	/**
	 * @return the tenant
	 */
	protected Tenant getTenant()
	{
		return tenant;
	}

	/**
	 * Sets tenant.
	 *
	 * @param tenant tenant
	 */
	public void setTenant(final Tenant tenant)
	{
		this.tenant = tenant;
	}

	/**
	 * Sets modelService.
	 *
	 * @param modelService modelService
	 */
	public void setModelService(ModelService modelService)
	{
		this.modelService = modelService;
	}

	/**
	 * Sets configurationService.
	 *
	 * @param configurationService configurationService
	 */
	public void setConfigurationService(ConfigurationService configurationService)
	{
		this.configurationService = configurationService;
	}

	public void setEventService(EventService eventService) {
		this.eventService = eventService;
	}
}
