/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.MoreObjects;
import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.cache.EasyRestResponseCacheKey;
import com.sap.cx.boosters.easyrest.cache.EasyRestExecutionCacheManager;
import com.sap.cx.boosters.easyrest.controller.EasyRestServiceController;
import com.sap.cx.boosters.easyrest.dao.EasyRestDao;
import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestPathMethod;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.regioncache.CacheValueLoader;
import de.hybris.platform.regioncache.key.CacheKey;
import de.hybris.platform.regioncache.key.CacheUnitValueType;
import de.hybris.platform.regioncache.region.CacheRegionProvider;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.ehcache.Cache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.util.UriTemplate;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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
    public static final String INTERNAL_SERVER_ERROR_TEXT = "Internal server error";
    public static final int HTTP_SUCCESS = 200;
    public static final String RESPONSE_CODE = "responseCode";

    @Autowired
    private EasyRestDao easyrestDaoImpl;

    @Qualifier("cacheRegionProvider")
    @Autowired
    private CacheRegionProvider cacheRegionProvider;

    @Autowired
    private EasyRestExecutionCacheManager cacheManager;
    @Autowired
    private UserService userService;

    @Override
    public List<EasyRestModel> getAllEasyRests() {

        return easyrestDaoImpl.findAllEasyRests();
    }

    @Override
    public List<EasyRestModel> getAllEasyRests(final EndpointType endpointType) {

        return easyrestDaoImpl.findAllEasyRests(endpointType);
    }

    /**
     * Get a map of the Easy REST paths. This is used to fail-fast with service not found
     */
    @Override
    public Map<EasyRestPathMethod, Map<String, String>> getEasyRestsByPath(final String path) {
        validateParameterNotNull(path, "Path must not be null");

        Map<EasyRestPathMethod, Map<String, String>> easyRestModels = new HashMap<>();

        var easyRestPathCacheRegion = cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").getFirst();

        //If cache is empty or there are no keys for current tenant, populate cache for the current tenant
        synchronized (this) {
            if (easyRestPathCacheRegion.getAllKeys().isEmpty()) {
                populateEasyRestPath();
            }

            if (easyRestPathCacheRegion.getAllKeys().stream().noneMatch(cacheKey -> Strings.CS.equals(cacheKey.getTenantId(), Registry.getCurrentTenantNoFallback().getTenantID()))) {
                populateEasyRestPath();
            }
        }

        for (CacheKey cacheKey : easyRestPathCacheRegion.getAllKeys()) {
            if (!Strings.CS.equals(cacheKey.getTenantId(), Registry.getCurrentTenantNoFallback().getTenantID())) {
                continue;
            }

            var uriTemplate = ((EasyRestPathCacheKey) cacheKey).getPath();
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
     * Populate easyRestPathCacheRegion with: - Key: TenantID, URI template(path), Method - Value: EasyRestPathMethod
     * (method and pk)
     */
    private void populateEasyRestPath() {
        var cacheRegion = cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").getFirst();
        List<EasyRestModel> easyRests = easyrestDaoImpl.findAllEasyRests();

        for (EasyRestModel easyRest : easyRests) {
            var uriTemplate = new UriTemplate(easyRest.getPath());

            cacheRegion.getWithLoader(new EasyRestPathCacheKey(Registry.getCurrentTenantNoFallback().getTenantID(), uriTemplate, easyRest.getMethod(), easyRest.getType()), (CacheValueLoader<EasyRestPathMethod>) key -> new EasyRestPathMethod(easyRest.getMethod(), easyRest.getType(), easyRest.getPk()));

        }
    }

    @Override
    public EasyRestResponse executeBySpring(final String springBean, final EasyRestContext ctx) {
        EasyRestModel easyRest = ctx.getEasyRest();
        final Cache<String, Object> cache = cacheManager.getCache(easyRest);

        // Uploaded files are not part of the key
        if (cache == null || (ctx.getParts() != null && !ctx.getParts().isEmpty())) {
            return executeInternal(springBean, ctx);
        }
        final String key = new EasyRestResponseCacheKey(ctx, getCurrentUser()).getKey();

        EasyRestResponse cachedResponse = (EasyRestResponse) cache.get(key);

        if (cachedResponse != null) {
            return cachedResponse;
        } else {
            LOG.info("Cache key: {} not found", key);
            var easyRestResponse = executeInternal(springBean, ctx);

            // A stream can be read only once
            if (easyRestResponse.getResponseCode() != INTERNAL_SERVER_ERROR && easyRestResponse.getStream() == null) {
                cache.put(key, easyRestResponse);
            }

            return easyRestResponse;
        }
    }

    /**
     * The user of the shop and the one that signed in, which can be a client without a user.
     */
    private String getCurrentUser() {
        final UserModel user = userService.getCurrentUser();
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (user == null ? "" : user.getUid()) + "\n" + (authentication == null ? "" : authentication.getName());
    }

    private EasyRestResponse executeInternal(final String springBean, final EasyRestContext ctx) {
        LOG.debug("Spring bean:[{}]", springBean);

        var easyRestResponse = new EasyRestResponse();
        Map<String, Object> response;

        try {
            var easyRestServiceController = (EasyRestServiceController) Registry.getApplicationContext().getBean(springBean);
            response = easyRestServiceController.execute(ctx.toMap());
            easyRestResponse = populateResponse(response);
        } catch (Exception e) { //NOSONAR
            LOG.error("Script execution error: {}", e.getMessage(), e);
            easyRestResponse.setResponseCode(INTERNAL_SERVER_ERROR);
            // The message can hold internal details. It is in the log only.
            easyRestResponse.setBody(INTERNAL_SERVER_ERROR_TEXT);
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

        var easyRestResponse = new EasyRestResponse();
        easyRestResponse.setResponseCode((Integer) response.get(RESPONSE_CODE));
        easyRestResponse.setBody(response.get("body"));
        easyRestResponse.setHeaders((Map<String, String>) response.get("headers"));
        easyRestResponse.setStream((InputStream) response.get("stream"));

        return easyRestResponse;
    }

    @Override
    public boolean isValidJSON(String json) {
        if (StringUtils.isBlank(json)) {
            return false;
        }
        var mapper = new ObjectMapper();
        try {
            mapper.readTree(json);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    public boolean isValidXML(String xmlBody) {
        if (xmlBody == null) {
            return true;
        }
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);

            // The names of the features start with http, not https. A parser that does not know them refuses them.
            setFeatureQuietly(factory, "http://apache.org/xml/features/disallow-doctype-decl", true);
            setFeatureQuietly(factory, "http://xml.org/sax/features/external-general-entities", false);
            setFeatureQuietly(factory, "http://xml.org/sax/features/external-parameter-entities", false);
            setFeatureQuietly(factory, "http://apache.org/xml/features/nonvalidating/load-external-dtd", false);

            var builder = factory.newDocumentBuilder();
            builder.parse(new ByteArrayInputStream(xmlBody.getBytes(StandardCharsets.UTF_8)));
        } catch (ParserConfigurationException | IOException | SAXException e) {
            return false;
        }

        return true;
    }

    private static void setFeatureQuietly(DocumentBuilderFactory factory, String feature, boolean value) {
        try {
            factory.setFeature(feature, value);
        } catch (ParserConfigurationException ignored) {
            LOG.debug("XML parser does not support feature '{}', skipping.", feature);
        }
    }

    public static class EasyRestPathCacheKey implements CacheKey {
        private static final String EASYREST_CACHE_TYPE_CODE = "__EASYREST__";

        private final String tenantId;
        private final UriTemplate path;
        private final HTTPMethods method;

        private final EndpointType endpointType;

        public EasyRestPathCacheKey(String tenantId, UriTemplate path, HTTPMethods method, EndpointType endpointType) {
            this.tenantId = tenantId;
            this.path = path;
            this.method = method;
            this.endpointType = endpointType;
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

        public EndpointType getEndpointType() {
            return endpointType;
        }

        public int hashCode() {
            return Objects.hash(tenantId, path, method, endpointType);
        }

        public boolean equals(final Object that) {
            if (that == null || getClass() != that.getClass()) {
                return false;
            }
            final EasyRestPathCacheKey other = (EasyRestPathCacheKey) that;
            return Objects.equals(this.tenantId, other.tenantId) && Objects.equals(this.path, other.path) && Objects.equals(this.method, other.method) && Objects.equals(this.endpointType, other.endpointType);
        }

        public String toString() {
            return MoreObjects.toStringHelper(this).add("tenantId", tenantId).add("path", path).add("method", method).add("endpointType", endpointType).toString();
        }


    }
}
