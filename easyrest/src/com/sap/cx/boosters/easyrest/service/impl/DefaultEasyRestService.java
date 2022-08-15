/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.MoreObjects;
import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.cache.EastRestResponseCacheKey;
import com.sap.cx.boosters.easyrest.cache.EasyRestExecutionCacheManager;
import com.sap.cx.boosters.easyrest.controller.EasyRestServiceController;
import com.sap.cx.boosters.easyrest.dao.EasyRestDao;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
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
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import net.sf.ehcache.Cache;
import net.sf.ehcache.Element;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.util.UriTemplate;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

/**
 * The default implementation of {@link EasyRestService}
 */
public class DefaultEasyRestService implements EasyRestService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyRestService.class);
    public static final int INTERNAL_SERVER_ERROR = 500;
    public static final int HTTP_SUCCESS = 200;
    public static final String RESPONSE_CODE = "responseCode";

    @Autowired
    private EasyRestDao easyrestDaoImpl;

    @Autowired
    private ModelService modelService;

    @Autowired
    private CacheRegionProvider cacheRegionProvider;

    @Autowired
    private EasyRestExecutionCacheManager cacheManager;

    private boolean executeByScriptEnabled;

    @Override
    public List<EasyRestModel> getAllEasyRests() {

        return easyrestDaoImpl.findAllEasyRests();
    }

    /**
     * Get a map of the Easy REST paths. This is used to fail-fast with service not found
     */
    @Override
    public Map<EasyRestPathMethod, Map<String, String>> getEasyRestsByPath(final String path) {
        validateParameterNotNull(path, "Path must not be null");

        Map<EasyRestPathMethod, Map<String, String>> easyRestModels = new HashMap<>();

        CacheRegion easyRestPathCacheRegion = cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").get(0);

        //If cache is empty, populate cache
        synchronized (this) {
            if (easyRestPathCacheRegion.getAllKeys().isEmpty()) {
                populateEasyRestPath();
            }
        }

        for (CacheKey cacheKey : easyRestPathCacheRegion.getAllKeys()) {
            if (!StringUtils.equals(cacheKey.getTenantId(), Registry.getCurrentTenantNoFallback().getTenantID())) {
                break;
            }

            UriTemplate uriTemplate = ((EasyRestPathCacheKey) cacheKey).getPath();
            if (uriTemplate.matches(path)) {
                EasyRestPathMethod easyRestMethod = (EasyRestPathMethod) easyRestPathCacheRegion.get(cacheKey);
                Map<String, String> pathParameters = uriTemplate.match(path);
                LOG.debug("EasyRestPathCacheKey found with key: {}, value: {}, pathParameters: {}", path, easyRestMethod, pathParameters);

                easyRestModels.put(easyRestMethod, pathParameters);
            }
        }

        return easyRestModels;
    }

    /**
     * Populate easyRestPathCacheRegion with:
     * - Key: TenantID, URI template(path), Method
     * - Value: EasyRestPathMethod (method and pk)
     */
    private void populateEasyRestPath() {
        EHCacheRegion cacheRegion = (EHCacheRegion) cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").get(0);
        List<EasyRestModel> easyRests = easyrestDaoImpl.findAllEasyRests();

        for (EasyRestModel easyRest : easyRests) {
            UriTemplate uriTemplate = new UriTemplate(easyRest.getPath());
            cacheRegion.getWithLoader(new EasyRestPathCacheKey(Registry.getCurrentTenantNoFallback().getTenantID(),
                    uriTemplate, easyRest.getMethod()), (CacheValueLoader<EasyRestPathMethod>) key ->
                    new EasyRestPathMethod(easyRest.getMethod(), easyRest.getPk()));
        }
    }

    @Override
    public EasyRestResponse executeByScript(final String script, final EasyRestContext ctx) {
        if(!executeByScriptEnabled){
            throw new UnsupportedOperationException("Execute by script is supported only in development mode.");
        }
        ctx.setScript(script);
        return executeBySpring("easyRestServiceScriptController", ctx);
    }

    @Override
    public EasyRestResponse executeBySpring(final String springBean, final EasyRestContext ctx) {
        EasyRestModel easyRest = ctx.getEasyRest();
        final Cache cache = cacheManager.getCache(easyRest);

        if (cache == null) {
            return executeInternal(springBean, ctx);
        }
        final String key = new EastRestResponseCacheKey(ctx).getKey();
        Element element = cache.get(key);

        if (element != null) {
            LOG.info("Cache key: {} found", key);
            return (EasyRestResponse) element.getObjectValue();
        } else {
            LOG.info("Cache key: {} not found", key);
            EasyRestResponse easyRestResponse = executeInternal(springBean, ctx);
            if (easyRestResponse.getResponseCode() != INTERNAL_SERVER_ERROR) {
                element = new Element(key, easyRestResponse);
                cache.put(element);
            }

            return easyRestResponse;
        }
    }

    private EasyRestResponse executeInternal(final String springBean, final EasyRestContext ctx) {
        LOG.debug("Spring bean:[{}]", springBean);
        LOG.debug("Executing Groovy script with parameters:{}", ctx);

        EasyRestResponse easyRestResponse = new EasyRestResponse();
        Map<String, Object> response;

        try {
            EasyRestServiceController easyRestServiceController = (EasyRestServiceController) Registry.getApplicationContext().getBean(springBean);
            response = easyRestServiceController.execute(ctx.toMap());
            easyRestResponse = populateResponse(response);
        } catch (Exception e) { //NOSONAR
            LOG.error("Script execution error: {}", e.getMessage(), e);
            easyRestResponse.setResponseCode(INTERNAL_SERVER_ERROR);
            easyRestResponse.setBody(e.getMessage());
        }

        return easyRestResponse;
    }

    @SuppressWarnings("unchecked")
    private EasyRestResponse populateResponse(Map<String, Object> response) {
        if (response != null) {
            if (response.get(RESPONSE_CODE) == null) {
                response.put(RESPONSE_CODE, HTTP_SUCCESS);
            } else {
                try {
                    int responseCode = ((Integer) response.get(RESPONSE_CODE));
                    response.put(RESPONSE_CODE, responseCode);
                } catch (ClassCastException e) {
                    response.put(RESPONSE_CODE, INTERNAL_SERVER_ERROR);
                    response.put("body", "Invalid response code");
                }
            }

            response.putIfAbsent("body", StringUtils.EMPTY);
        } else {
            response = new HashMap<>();
            response.put(RESPONSE_CODE, HTTP_SUCCESS);
            response.put("body", StringUtils.EMPTY);
        }

        EasyRestResponse easyRestResponse = new EasyRestResponse();
        easyRestResponse.setResponseCode((Integer) response.get(RESPONSE_CODE));
        easyRestResponse.setBody((String) response.get("body"));
        easyRestResponse.setHeaders((Map<String, String>) response.get("headers"));
        easyRestResponse.setStream((InputStream) response.get("stream"));

        return easyRestResponse;
    }

    @Override
    public boolean isValidJSON(String json) {
        if (json == null) {
            return true;
        }
        ObjectMapper mapper = new ObjectMapper();
        try {
            mapper.readTree(json);
        } catch (IOException e) {
            return true;
        }
        return false;
    }

    @Override
    public boolean isValidXML(String xmlBody) {
        if(xmlBody == null){
            return true;
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // Disallow DTDs to prevent XEE
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.parse(new ByteArrayInputStream(xmlBody.getBytes(Charset.defaultCharset())));
        }catch (ParserConfigurationException | IOException | SAXException e) {
            return false;
        }

        return true;
    }

    public void setExecuteByScriptEnabled(boolean executeByScriptEnabled) {
        this.executeByScriptEnabled = executeByScriptEnabled;
    }

    public class EasyRestPathMethod {
        private final HTTPMethods method;
        private final PK pk;

        public EasyRestPathMethod(HTTPMethods method, PK pk) {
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
            return modelService.get(pk);
        }

        public String toString() {
            return MoreObjects.toStringHelper(this)
                    .add("method", method)
                    .add("pk", pk)
                    .toString();
        }

    }

    public static class EasyRestPathCacheKey implements CacheKey {
        private static final String EASYREST_CACHE_TYPE_CODE = "__EASYREST__";

        private final String tenantId;
        private final UriTemplate path;
        private final HTTPMethods method;

        public EasyRestPathCacheKey(String tenantId, UriTemplate path, HTTPMethods method) {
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

        public int hashCode() {
            return Objects.hash(tenantId, path, method);
        }

        public boolean equals(final Object that) {
            if (that == null || getClass() != that.getClass()) {
                return false;
            }
            final EasyRestPathCacheKey other = (EasyRestPathCacheKey) that;
            return
                    Objects.equals(this.tenantId, other.tenantId) &&
                            Objects.equals(this.path, other.path) &&
                            Objects.equals(this.method, other.method);
        }

        public String toString() {
            return MoreObjects.toStringHelper(this)
                    .add("tenantId", tenantId)
                    .add("path", path)
                    .add("method", method)
                    .toString();
        }


    }
}
