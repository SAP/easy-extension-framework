/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.MoreObjects;
import com.sap.cx.boosters.easyrest.controller.EasyServiceController;
import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.cache.EastRestResponseCacheKey;
import com.sap.cx.boosters.easyrest.dao.EasyRestDao;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import de.hybris.platform.core.PK;
import de.hybris.platform.core.Registry;
import de.hybris.platform.regioncache.CacheValueLoadException;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.util.UriTemplate;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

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
	
	@Override
	public List<EasyRestModel> getAllEasyRests() {

		return easyrestDaoImpl.findAllEasyRests();
	}
	
	@Override	
	public Map<EasyRestPathMethod, Map<String, String>> getEasyRestsByPath(final String path) {
		validateParameterNotNull(path, "Path must not be null");
		
		Map<EasyRestPathMethod, Map<String, String>> easyRestModels = new HashMap<EasyRestPathMethod, Map<String, String>>();
		
		CacheRegion cacheRegion = cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").get(0);
		
		//If cache is empty, populate cache
		synchronized(this){		    
			if (cacheRegion.getAllKeys().size() == 0)
				populateEasyRestPath();
		}
				
		for (CacheKey cacheKey  : cacheRegion.getAllKeys())
		{
			if (cacheKey.getTenantId() != Registry.getCurrentTenantNoFallback().getTenantID())
				break;
			
			UriTemplate uriTemplate = ((EasyRestPathCacheKey)cacheKey).getPath();
			if (uriTemplate.matches(path))
			{
				EasyRestPathMethod easyRestMethod = (EasyRestPathMethod) cacheRegion.get(cacheKey);
				Map<String, String> pathParameters = uriTemplate.match(path);
				LOG.debug("EasyRestPathCacheKey found with key: {}, value: {}, pathParameters: {}", path, easyRestMethod, pathParameters);
						
				easyRestModels.put(easyRestMethod, pathParameters);
			}
		}		
		
		return easyRestModels;
	}
	
	private void populateEasyRestPath() {
		
		EHCacheRegion cacheRegion = (EHCacheRegion) cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").get(0);
		List<EasyRestModel> easyRests =  easyrestDaoImpl.findAllEasyRests();
		
		for (EasyRestModel easyRest : easyRests)
		{
			UriTemplate uriTemplate = new UriTemplate(easyRest.getPath());
			cacheRegion.getWithLoader(new EasyRestPathCacheKey(Registry.getCurrentTenantNoFallback().getTenantID(), uriTemplate, easyRest.getMethod()), new CacheValueLoader<EasyRestPathMethod>() {
				public EasyRestPathMethod load(final CacheKey key) {
					return new EasyRestPathMethod(easyRest.getMethod(), easyRest.getPk());
			    }
			});		
		}
		
		return;
	}

	@Override
	public EasyRestResponse executeByScript(String script, final EasyRestContext ctx) {
		LOG.debug("Groovy Script:[{}]", script);
		LOG.debug("Executing Groovy script with parameters:{}", ctx.toMap());

        EHCacheRegion cache = (EHCacheRegion)cacheRegionProvider.getRegionByName("easyRestScriptExecutionCacheRegion").get(0);
        EastRestResponseCacheKey key = new EastRestResponseCacheKey(Registry.getCurrentTenantNoFallback().getTenantID(), ctx);
		if(cache.containsKey(key)) {
			LOG.debug("Retrieving script response from cache:[{}]", key);
			final EasyRestResponse cachedResponse = (EasyRestResponse)cache.get(key);
			LOG.debug("Script response from cache:[{}]", cachedResponse);
			return cachedResponse;
		} else {
			LOG.debug("Executing script...");
			EasyRestResponse easyRestResponse = new EasyRestResponse();

			final Map<String, Object> result = this.executeByScript(script, ctx.toMap());

			easyRestResponse.setResponseCode((Integer) result.get("responseCode"));
			easyRestResponse.setBody((String) result.get("body"));
			LOG.debug("Adding script response to cache:[{}]", key);
            cache.getWithLoader(key, new CacheValueLoader() {
                @Override
                public Object load(CacheKey cacheKey) throws CacheValueLoadException {
                    return easyRestResponse;
                }
            });

			return easyRestResponse;
		}
	}

	private Map<String, Object> executeByScript(final String script, final Map<String, Object> ctx) {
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
	
	@Override
	public EasyRestResponse executeBySpring(final String springBean, final EasyRestContext ctx) {        		
		LOG.debug("Spring bean:[{}]", springBean);
		LOG.debug("Executing Groovy script with parameters:{}", ctx);
		
		Map<String, Object> response = new HashMap<String, Object>();
		
		try {		
			EasyServiceController easyRestController = (EasyServiceController) Registry.getApplicationContext().getBean(springBean);
			
			response = easyRestController.execute(ctx.toMap());

			if (response != null)
			{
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
		
		EasyRestResponse easyRestResponse = new EasyRestResponse();
		easyRestResponse.setResponseCode((Integer) response.get("responseCode"));
		easyRestResponse.setBody((String) response.get("body"));
		
		return easyRestResponse;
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
	
	public class EasyRestPathMethod
    {
		private final HTTPMethods method;
		private final PK pk;
		
		public EasyRestPathMethod(HTTPMethods method, PK pk)
		{
			this.method = method;
			this.pk = pk;
		}
		
		/**
		 * @return the methods
		 */
		public HTTPMethods getMethod() {
			return method;
		}		

		/**
		 * @return the pk
		 */
		public PK getPk() {
			return pk;
		}
		
		public EasyRestModel getEasyRestModel() {
			return (EasyRestModel) modelService.get(pk);
		}
		
        public String toString()
        {
            return MoreObjects.toStringHelper(this)
            									.add("method", method)
                                                .add("pk", pk)
                                                .toString();
        }
		
    }
		
	public class EasyRestPathCacheKey implements CacheKey
    {
		private static final String EASYREST_CACHE_TYPE_CODE = "__EASYREST__";
		
		private final String tenantId;
		private final UriTemplate path;
		private final HTTPMethods method;
        
		public EasyRestPathCacheKey(String tenantId, UriTemplate path, HTTPMethods method)
		{
			this.tenantId = tenantId;
			this.path = path;
			this.method = method;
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
		
		public UriTemplate getPath() {		
			return this.path;
		}
		

		public HTTPMethods getMethod() {
			return method;
		}		
		
        public int hashCode()
        {
            return Objects.hash(tenantId, path, method);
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
            		Objects.equals(this.path, other.path) &&
            		Objects.equals(this.method, other.method);
        }
        
        public String toString()
        {
            return MoreObjects.toStringHelper(this)
            									.add("tenantId", tenantId)
                                                .add("path", path)
                                                .add("method", method)
                                                .toString();
        }

		
    }
}