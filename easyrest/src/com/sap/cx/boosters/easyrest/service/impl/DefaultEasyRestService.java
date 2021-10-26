/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service.impl;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.MoreObjects;
import com.sap.cx.boosters.easyrest.dao.EasyRestDao;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;

import de.hybris.platform.core.PK;
import de.hybris.platform.core.Registry;
import de.hybris.platform.regioncache.CacheValueLoader;
import de.hybris.platform.regioncache.key.CacheKey;
import de.hybris.platform.regioncache.key.CacheUnitValueType;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.regioncache.region.CacheRegionProvider;
import de.hybris.platform.regioncache.region.impl.EHCacheRegion;
import de.hybris.platform.scripting.engine.ScriptExecutable;
import de.hybris.platform.scripting.engine.ScriptExecutionResult;
import de.hybris.platform.scripting.engine.ScriptingLanguagesService;
import de.hybris.platform.scripting.engine.content.ScriptContent;
import de.hybris.platform.scripting.engine.content.impl.SimpleScriptContent;
import de.hybris.platform.scripting.enums.ScriptType;
import de.hybris.platform.servicelayer.model.ModelService;

public class DefaultEasyRestService implements EasyRestService {

	private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyRestService.class);

	@Autowired
	private EasyRestDao easyrestDaoImpl;
	
	@Autowired
	private ModelService modelService;
	
	@Autowired
	private ScriptingLanguagesService scriptingLanguagesService;
	
	@Autowired
	private CacheRegionProvider cacheRegionProvider;
	
	private static boolean EASYRESTPATH_CACHE_ENABLED = false;
	
	@Override
	public List<EasyRestModel> getAllEasyRests() {

		return easyrestDaoImpl.findAllEasyRests();
	}
	
	@Override
	public List<EasyRestModel> getEasyRestsByPath(final String path) {
		//First step to be able to have path parameters using message format
		//We should add / at the end and use startsWith and then convert the rest
		if (EASYRESTPATH_CACHE_ENABLED)
			return getEasyRestsByPathFromCache(path);
		else
			return easyrestDaoImpl.findEasyRestsByPath(path);
	}
	
	private List<EasyRestModel> getEasyRestsByPathFromCache(final String path) {
		validateParameterNotNull(path, "Path must not be null");
		
		CacheRegion cacheRegion = cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").get(0);
		
		//Cache is empty, populate cache	
		if (cacheRegion.getAllKeys().size() == 0)
			populateEasyRestPath();
		
		//Get cache value
		PK pk = (PK) cacheRegion.get(new EasyRestPathCacheKey(Registry.getCurrentTenantNoFallback().getTenantID(),path));
		if (pk == null)
			return new ArrayList<EasyRestModel>();
		
		LOG.debug("EasyRestPathCacheKey found with key: {key}, value: {pk} ", path, pk);
		
		List<EasyRestModel> easyRestModels = new ArrayList<EasyRestModel>();
		easyRestModels.add(modelService.get(pk));
		
		return easyRestModels;
	}
	
	//@TODO It will not work with multiple method
	//The value should be a map with the method and pk
	private void populateEasyRestPath() {
		
		EHCacheRegion cacheRegion = (EHCacheRegion) cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").get(0);
		List<EasyRestModel> easyRests =  easyrestDaoImpl.findAllEasyRests();
		
		for (EasyRestModel easyRest : easyRests)
		{
			cacheRegion.getWithLoader(new EasyRestPathCacheKey(Registry.getCurrentTenantNoFallback().getTenantID(), easyRest.getPath()), new CacheValueLoader<PK>() {
				public PK load(final CacheKey key) {
			        return easyRest.getPk();
			    }
			});
			
		}
		
		return;
	}	
	
	@Override
	public EasyRestModel getEasyRestByPathAndMethod(final String path, final String method) {

		return easyrestDaoImpl.findEasyRestByPathAndMethod(path, method);
	}
	
	@Override
	public Map<String, Object> execute(final String script, final Map<String, Object> ctx) {        		
		LOG.debug("Groovy Script:[{}]", script);
		LOG.debug("Executing Groovy script with parameters:{}", ctx);
		
		Map<String, Object> response = new HashMap<String, Object>();
		ctx.put("response", response);
		
		try {		
			ScriptContent scriptContent = new SimpleScriptContent(ScriptType.GROOVY.getCode(), script);
			ScriptExecutable executable = scriptingLanguagesService.getExecutableByContent(scriptContent);
			ScriptExecutionResult result = executable.execute(ctx);

			if (result.getScriptResult() != null)
			{
				response = (Map<String, Object>) result.getScriptResult();
				if (response.get("responseCode") == null)
					response.put("responseCode", 200);
				else
				{
					try {
						int responseCode = ((Integer) response.get("responseCode"));
						response.put("responseCode", responseCode);
					} catch (ClassCastException e) {
						response.put("responseCode", 500);
						response.put("body", "Invalid response code");
					}
				}
								
				if (response.get("body") == null)
					response.put("body", "");
			}
			else
			{
				response.put("responseCode", 200);
				response.put("body", "");
			}

		} catch (Exception e) {
			LOG.error("Script execution error: " + e.getMessage());
			response.put("responseCode", 500);
			response.put("body", e.getMessage());
		}
		return response;
	}
	
	public boolean isValidJSON(String json)
	{
		if (json==null)
			return true;
		
		ObjectMapper mapper = new ObjectMapper();
	    try {	    	
	    	mapper.readTree(json);
	    } catch(JsonProcessingException e){
	    	return false;
	    } catch (IOException e) {
	    	return false;
		}	    
		return true;
	}
	
	//@TODO To implement
	public boolean isValidXML(String body)
	{
		return true;
	}

	public class EasyRestPathCacheKey implements CacheKey
    {
		private static final String EASYREST_CACHE_TYPE_CODE = "__EASYREST__";
		
		private final String tenantId;
		private final String path;
        
		public EasyRestPathCacheKey(String tenantId, String path)
		{
			this.tenantId = tenantId;
			this.path = path;
		}

		@Override
		public CacheUnitValueType getCacheValueType() {
			return CacheUnitValueType.SERIALIZABLE;
		}

		@Override
		public Object getTypeCode() {
			return EASYREST_CACHE_TYPE_CODE;
		}

		@Override
		public String getTenantId() {		
			return this.tenantId;
		}
		
		public String getPath() {		
			return this.path;
		}
		
        public int hashCode()
        {
            return Objects.hash(tenantId, path);
        }		

        public boolean equals(final Object that)
        {
            if (that == null || getClass() != that.getClass())
            {
                return false;
            }
            final EasyRestPathCacheKey other = (EasyRestPathCacheKey) that;
            return
            		Objects.equals(this.tenantId, other.tenantId) &&
            		Objects.equals(this.path, other.path);
        }
 
        
        public String toString()
        {
            return MoreObjects.toStringHelper(this)
            									.add("tenantId", tenantId)
                                                .add("path", path)
                                                .toString();
        }

		
    }
}