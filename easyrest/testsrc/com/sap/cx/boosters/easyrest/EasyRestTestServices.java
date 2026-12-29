/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest;

import com.sap.cx.boosters.easyrest.controller.EasyRestServiceController;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.catalog.CatalogVersionService;
import de.hybris.platform.catalog.model.CatalogUnawareMediaModel;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.media.MediaService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.user.UserService;
import jakarta.servlet.http.Part;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * The code behind the services of <code>projectdata_easyrest.impex</code>. It is part of the tests only, because
 * most of these services need no authentication.
 */
final class EasyRestTestServices {

    private static final String BEAN_PREFIX = "easyRestTest.";

    private EasyRestTestServices() {
    }

    /**
     * Adds a Spring bean for each test service and assigns it to the service.
     */
    static void register() {
        final Function<Map<String, Object>, Map<String, Object>> hello =
                ctx -> body("hello " + map(ctx, "parameters").get("firstname"));
        final Function<Map<String, Object>, Map<String, Object>> date = ctx -> body("Date:" + Instant.now());

        register("testGet", hello);
        register("testPathParameters", ctx -> body("hello " + map(ctx, "pathParameters").get("firstname") + " "
                + map(ctx, "pathParameters").get("lastname")));
        register("testPostJSON", ctx -> body("hello " + map(ctx, "body").get("firstname")));
        register("testPostForm", hello);
        register("testPostFormCSRF", hello);
        register("testOAuth", hello);
        register("testBasicAuth", hello);
        register("testJwtAuth", hello);
        register("testNoAuth", hello);
        register("testGetCurrentUser", ctx -> body("Current user name: "
                + bean("userService", UserService.class).getCurrentUser().getUid()));
        register("testHeadersParameters", ctx -> body("key: " + map(ctx, "headers").get("key")));
        register("testHeadersResponse", ctx -> with(body(""), "headers", Map.of("key", "value")));
        register("testFlexsearchtotalcount", EasyRestTestServices::countResults);
        register("testCacheControl", date);
        register("testCacheTTL", date);
        register("testGetParametersValues", EasyRestTestServices::helloAll);
        register("testPostFormParametersValues", EasyRestTestServices::helloAll);
        register("testStream", EasyRestTestServices::stream);
        register("testFileupload", ctx -> body(file(ctx).getSubmittedFileName()));
        register("testCreatemedia", EasyRestTestServices::createMedia);
    }

    private static void register(final String name, final Function<Map<String, Object>, Map<String, Object>> service) {
        final ConfigurableListableBeanFactory beans =
                ((ConfigurableApplicationContext) Registry.getCoreApplicationContext()).getBeanFactory();
        final String beanName = BEAN_PREFIX + name;
        if (!beans.containsSingleton(beanName)) {
            beans.registerSingleton(beanName, (EasyRestServiceController) service::apply);
        }

        final EasyRestModel example = new EasyRestModel();
        example.setName(name);
        final EasyRestModel model = bean("flexibleSearchService", FlexibleSearchService.class).getModelByExample(example);
        model.setSpringBean(beanName);
        bean("modelService", ModelService.class).save(model);
    }

    private static Map<String, Object> helloAll(final Map<String, Object> ctx) {
        return body("hello " + String.join(" ", (String[]) map(ctx, "parametersValues").get("name")));
    }

    private static Map<String, Object> countResults(final Map<String, Object> ctx) {
        // The search restrictions of the anonymous user need them in the session
        bean("catalogVersionService", CatalogVersionService.class).setSessionCatalogVersions(List.of());
        return body(String.valueOf(bean("flexibleSearchService", FlexibleSearchService.class)
                .search((String) map(ctx, "body").get("query")).getTotalCount()));
    }

    private static Map<String, Object> stream(final Map<String, Object> ctx) {
        final MediaService mediaService = bean("mediaService", MediaService.class);
        final var media = mediaService.getMedia((String) map(ctx, "parameters").get("media"));
        final Map<String, Object> response = with(new HashMap<>(), "stream", mediaService.getStreamFromMedia(media));
        return with(response, "headers", Map.of("content-type", media.getMime(),
                "content-length", String.valueOf(media.getSize())));
    }

    private static Map<String, Object> createMedia(final Map<String, Object> ctx) {
        final ModelService modelService = bean("modelService", ModelService.class);
        final CatalogUnawareMediaModel media = modelService.create(CatalogUnawareMediaModel.class);
        media.setCode("easyrest_test_" + UUID.randomUUID());
        modelService.save(media);
        try (InputStream content = file(ctx).getInputStream()) {
            bean("mediaService", MediaService.class).setStreamForMedia(media, content);
            return body(media.getSize() > 0 ? "OK" : "The media is empty");
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            modelService.remove(media);
        }
    }

    private static Part file(final Map<String, Object> ctx) {
        return ((Collection<?>) ctx.get("files")).stream().map(Part.class::cast)
                .filter(part -> "file".equals(part.getName())).findFirst().orElseThrow();
    }

    private static Map<String, Object> body(final Object body) {
        return with(new HashMap<>(), "body", body);
    }

    private static Map<String, Object> with(final Map<String, Object> response, final String key, final Object value) {
        response.put(key, value);
        return response;
    }

    private static Map<?, ?> map(final Map<String, Object> ctx, final String key) {
        return (Map<?, ?>) ctx.get(key);
    }

    private static <T> T bean(final String name, final Class<T> type) {
        return Registry.getApplicationContext().getBean(name, type);
    }
}
