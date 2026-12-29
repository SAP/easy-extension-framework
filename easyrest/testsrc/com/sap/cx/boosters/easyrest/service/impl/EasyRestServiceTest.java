/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service.impl;

import com.sap.cx.boosters.easy.core.auth.jwt.EasyLoginService;
import com.sap.cx.boosters.easy.core.auth.jwt.utils.EasyJwt;
import com.sap.cx.boosters.easyrest.TestSetupUtils;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Config;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@IntegrationTest
public class EasyRestServiceTest extends ServicelayerJUnit5BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestServiceTest.class);

    @Resource
    private ConfigurationService configurationService;

    @Resource
    private EasyLoginService easyLoginService;

    /** The answer does not tell the caller why a token was refused */
    private static final String AUTHENTICATION_REQUIRED = "Authentication required";

    public static final String USERNAME = UUID.randomUUID().toString();
    public static final String PASSWORD = UUID.randomUUID().toString();
    public static final String CLIENT_ID = UUID.randomUUID().toString();
    public static final String CLIENT_SECRET = UUID.randomUUID().toString();

    @TempDir
    Path tempDir;

    @BeforeAll
    static void setUpClass() throws Exception {
        TestSetupUtils.loadData();
        TestSetupUtils.startServer();
    }

    @AfterAll
    static void tearDownClass() {
        TestSetupUtils.stopServer();
    }

    @BeforeEach
    public void setUp() {
        RestAssured.useRelaxedHTTPSValidation();
        assumeTrue(isServerOfTestTenant(), "No server with the tenant of the tests at " + https("")
                + ". Set easyrest.tests.embedded.server.enabled=true to start one");
    }

    // ── Simple GET requests – parameterized ──────────────────────────────────
    // Each case: issue a single GET, assert on body matcher and HTTP status.
    // Cases with header assertions use a dedicated @Test (see below).

    static Stream<Arguments> simpleGetCases() {
        return Stream.of(
                Arguments.of("valid GET with query param",
                        https("/testGet?firstname={firstname}"),
                        new Object[]{"Yannick"},
                        equalTo("hello Yannick"), 200),
                Arguments.of("service not found",
                        http("/testGet2"),
                        new Object[0],
                        startsWith("Service not found"), 404),
                Arguments.of("valid GET without TLS",
                        http("/testGet?firstname={firstname}"),
                        new Object[]{"Yannick"},
                        equalTo("hello Yannick"), 200),
                Arguments.of("invalid HTTP method",
                        http("/testPostJSON"),
                        new Object[0],
                        equalTo("Invalid method"), 404),
                Arguments.of("not authenticated",
                        https("/testOAuth?firstname=Yannick"),
                        new Object[0],
                        anything(), 401),
                Arguments.of("no auth required",
                        https("/testNoAuth?firstname={firstname}"),
                        new Object[]{"Yannick"},
                        equalTo("hello Yannick"), 200),
                Arguments.of("path parameters",
                        https("/testPathParameters/{firstname}/{lastname}"),
                        new Object[]{"Yannick", "Robin"},
                        equalTo("hello Yannick Robin"), 200),
                Arguments.of("multi-value query parameters",
                        https("/testGetParametersValues?name={name1}&name={name2}"),
                        new Object[]{"Yannick", "Robin"},
                        equalTo("hello Yannick Robin"), 200),
                Arguments.of("header echo",
                        https("/testHeadersParameters"),
                        new Object[0],
                        equalTo("key: value"), 200)
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("simpleGetCases")
    void simpleGet_returnsExpectedBodyAndStatus(final String label,
            final String url,
            final Object[] urlParams,
            final org.hamcrest.Matcher<String> bodyMatcher,
            final int expectedStatus) {
        // The "header echo" case requires a pre-set request header
        var spec = urlParams.length == 0
                ? when().get(url)
                : when().get(url, urlParams);

        // special-case: testHeadersParameters needs the "key" header
        if (url.contains("testHeadersParameters")) {
            spec = given().header("key", "value").when().get(url, urlParams);
        }

        spec.then()
                .body(bodyMatcher)
                .statusCode(expectedStatus);
    }

    // ── POST – valid JSON body ────────────────────────────────────────────────

    @Test
    public void test_valid_post_json() {
        Map<String, String> body = new HashMap<>();
        body.put("firstname", "Yannick");
        body.put("lastname", "Robin");

        given()
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post(https("/testPostJSON"))
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    // ── POST – form ───────────────────────────────────────────────────────────

    @Test
    public void test_valid_post_form() {
        given()
                .contentType(ContentType.URLENC)
                .formParam("firstname", "Yannick")
                .formParam("lastname", "Robin")
                .when()
                .post(https("/testPostForm"))
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    // ── POST – CSRF ───────────────────────────────────────────────────────────

    @Test
    public void test_valid_post_form_csrf_token() {
        final String uuid = "961cb5b1-292a-45e7-a579-49cb96541c88";
        given()
                .cookie("XSRF-TOKEN", uuid)
                .contentType(ContentType.URLENC)
                .formParam("firstname", "Yannick")
                .formParam("lastname", "Robin")
                .formParam("_csrf", uuid)
                .when()
                .post(https("/testPostFormCSRF"))
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    @Test
    public void test_invalid_post_form_csrf_token_mismatch() {
        final String uuid = "961cb5b1-292a-45e7-a579-49cb96541c88";
        given()
                .cookie("XSRF-TOKEN", uuid)
                .contentType(ContentType.URLENC)
                .formParam("firstname", "Yannick")
                .formParam("lastname", "Robin")
                .formParam("_csrf", "1234abcd-0000-1111-2222-1234567890ab")
                .when()
                .post(https("/testPostFormCSRF"))
                .then()
                .body(equalTo("Invalid CSRF token"))
                .statusCode(403);
    }

    // ── POST – content-type / JSON format errors ──────────────────────────────

    @Test
    public void test_invalid_content_type() {
        given()
                .contentType(ContentType.URLENC)
                .when()
                .post(https("/testPostJSON"))
                .then()
                .body(equalTo("Invalid content type"))
                .statusCode(400);
    }

    @Test
    public void test_invalid_json_format() {
        // deliberately malformed JSON: closing quote of "Robin" is missing
        final String malformedJson = "{\"firstname\":\"Yannick\", \"lastname\":\"Robin}";
        given()
                .contentType(ContentType.JSON)
                .body(malformedJson)
                .when()
                .post(https("/testPostJSON"))
                .then()
                .body(equalTo("Invalid JSON format"))
                .statusCode(400);
    }

    // ── POST – form with multi-value params ───────────────────────────────────

    @Test
    public void test_post_form_parametersValues() {
        given()
                .contentType(ContentType.URLENC)
                .formParam("name", "Yannick")
                .formParam("name", "Robin")
                .when()
                .post(https("/testPostFormParametersValues"))
                .then()
                .body(equalTo("hello Yannick Robin"))
                .statusCode(200);
    }

    // ── POST – flexible search ────────────────────────────────────────────────

    @Test
    public void test_flexible_search() {
        final Map<String, String> query = new HashMap<>();
        query.put("query", "SELECT {pk} FROM {PRODUCT}");

        given()
                .contentType(ContentType.JSON)
                .body(query)
                .when()
                .post(https("/testFlexsearchtotalcount"))
                .then()
                .body(equalTo("0"))
                .statusCode(200);
    }

    // ── GET – response headers ────────────────────────────────────────────────
    // Kept separate: assertion is on a response header, not body.

    @Test
    public void test_headers_response() {
        when()
                .get(https("/testHeadersResponse"))
                .then()
                .header("key", "value");
    }

    // ── OAuth ─────────────────────────────────────────────────────────────────

    @Test
    public void test_oauth_get_token() {
        given()
                .contentType(ContentType.URLENC)
                .formParam("client_id", CLIENT_ID)
                .formParam("client_secret", CLIENT_SECRET)
                .formParam("grant_type", "client_credentials")
                .when()
                .post(server("https", "embeddedserver.ssl.port") + "/authorizationserver_junit/oauth/token")
                .then()
                .body("access_token", not(emptyOrNullString()))
                .header(HttpHeaders.CACHE_CONTROL, equalTo("no-cache, no-store, max-age=0, must-revalidate"))
                .statusCode(200);
    }

    @Test
    public void test_valid_oauth() {
        final Response response = given()
                .contentType(ContentType.URLENC)
                .formParam("client_id", CLIENT_ID)
                .formParam("client_secret", CLIENT_SECRET)
                .formParam("grant_type", "client_credentials")
                .when()
                .post(server("https", "embeddedserver.ssl.port") + "/authorizationserver_junit/oauth/token");

        final String accessToken = response.path("access_token");
        assertNotNull(accessToken);

        given()
                .auth().preemptive().oauth2(accessToken)
                .when()
                .get(https("/testOAuth?firstname=Yannick"))
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    // ── Current user ──────────────────────────────────────────────────────────

    @Test
    public void test_get_current_user() {
        final String jwtToken = authenticateWithJwt();
        assertNotNull(jwtToken);

        given()
                .header("Authorization", "Bearer " + jwtToken)
                .when()
                .get(https("/testGetCurrentUser"))
                .then()
                .body(equalTo("Current user name: " + USERNAME))
                .statusCode(200);
    }

    // ── Basic Auth ────────────────────────────────────────────────────────────

    @Test
    public void test_basic_auth() {
        when()
                .get(https("/testBasicAuth?firstname={firstname}"), "Yannick")
                .then()
                .body(equalTo("Basic Auth Required"))
                .statusCode(401);

        given()
                .auth().preemptive().basic(USERNAME, PASSWORD)
                .when()
                .get(https("/testBasicAuth?firstname={firstname}"), "Yannick")
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    // ── JWT Auth ──────────────────────────────────────────────────────────────

    @Test
    public void test_jwt_auth() {
        when()
                .get(https("/testJwtAuth"))
                .then()
                .body(equalTo(AUTHENTICATION_REQUIRED))
                .statusCode(401);

        final String jwtToken = authenticateWithJwt();
        assertNotNull(jwtToken);

        given()
                .header("Authorization", "Bearer " + jwtToken)
                .when()
                .get(https("/testJwtAuth?firstname={firstname}"), "Yannick")
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    @Test
    public void test_jwt_auth_expired() {
        when()
                .get(https("/testJwtAuth"))
                .then()
                .body(equalTo(AUTHENTICATION_REQUIRED))
                .statusCode(401);

        final String originalExpiry = configurationService.getConfiguration().getString("easycore.jwt.token.expiry");
        configurationService.getConfiguration().setProperty("easycore.jwt.token.expiry", "1");

        final String jwtToken = authenticateWithJwt();
        configurationService.getConfiguration().setProperty("easycore.jwt.token.expiry", originalExpiry);
        assertNotNull(jwtToken);

        await()
                .pollInSameThread()
                .atMost(10, TimeUnit.SECONDS)
                .pollInterval(1, TimeUnit.SECONDS)
                .untilAsserted(() -> given()
                        .header("Authorization", "Bearer " + jwtToken)
                        .when()
                        .get(https("/testJwtAuth?firstname={firstname}"), "Yannick")
                        .then()
                        .body(equalTo(AUTHENTICATION_REQUIRED))
                        .statusCode(401));
    }

    @Test
    public void test_jwt_logout() {
        final String jwtToken = authenticateWithJwt();
        assertNotNull(jwtToken);

        given()
                .header("Authorization", "Bearer " + jwtToken)
                .when()
                .get(https("/testJwtAuth?firstname={firstname}"), "Yannick")
                .then()
                .statusCode(200);

        easyLoginService.addJwtToBlacklist(jwtToken);

        given()
                .header("Authorization", "Bearer " + jwtToken)
                .when()
                .get(https("/testJwtAuth?firstname={firstname}"), "Yannick")
                .then()
                .body(equalTo(AUTHENTICATION_REQUIRED))
                .statusCode(401);
    }

    // ── Cache ─────────────────────────────────────────────────────────────────

    @Test
    public void test_cache_control() {
        when()
                .get(https("/testCacheControl"))
                .then()
                .body(startsWith("Date:"))
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600");
    }

    @Test
    public void test_cache_ttl() {
        final String body = when()
                .get(https("/testCacheTTL"))
                .body().asString();

        when()
                .get(https("/testCacheTTL"))
                .then()
                .body(startsWith("Date:"))
                .body(equalTo(body));
    }

    @Test
    public void test_cache_over_ttl() {
        final String initialBody = when()
                .get(https("/testCacheTTL"))
                .body().asString();

        await()
                .pollInSameThread()
                .atMost(6, TimeUnit.SECONDS)
                .pollInterval(1, TimeUnit.SECONDS)
                .untilAsserted(() -> when()
                        .get(https("/testCacheTTL"))
                        .then()
                        .body(startsWith("Date:"))
                        .body(not(equalTo(initialBody))));
    }

    // ── File upload / stream / media ──────────────────────────────────────────

    @Test
    public void test_file_upload() {
        final File file = uploadFile();
        assertNotNull(file, "Temp file must be created");

        given().multiPart("file", file, "text/plain")
                .when().post(https("/testFileupload"))
                .then()
                .statusCode(200)
                .body(startsWith(file.getName()));
    }

    @Test
    public void test_stream() {
        final Response response = when()
                .get(https("/testStream?media={mediaCode}"), "test_stream_00000001");
        try (InputStream inputStream = response.asInputStream()) {
            final byte[] fileContent = inputStream.readAllBytes();
            when()
                    .get(https("/testStream?media={mediaCode}"), "test_stream_00000001")
                    .then()
                    .statusCode(200)
                    .body(equalTo(new String(fileContent)))
                    .header("content-type", startsWith("image/png"))
                    .header("content-length", String.valueOf(fileContent.length));
        } catch (IOException e) {
            LOG.error("Error reading file content", e);
        }
    }

    @Test
    public void test_create_media() {
        final File file = uploadFile();

        given().multiPart("file", file, "text/plain")
                .when().post(https("/testCreatemedia"))
                .then()
                .statusCode(200)
                .body(equalTo("OK"));
    }

    // ── CORS ──────────────────────────────────────────────────────────────────

    @Test
    public void test_cors_fallback() {
        final String originalDefault      = configurationService.getConfiguration().getString("corsfilter.default.allowedOrigins", null);
        final String originalEasyRest     = configurationService.getConfiguration().getString("corsfilter.easyrest.allowedOrigins", null);
        final String originalEasyRestGroup = configurationService.getConfiguration().getString("corsfilter.easyrest-test.allowedOrigins", null);
        try {
            configurationService.getConfiguration().setProperty("corsfilter.default.allowedOrigins",     "https://origin.default");
            configurationService.getConfiguration().setProperty("corsfilter.easyrest.allowedOrigins",    "https://origin.easyRest");
            configurationService.getConfiguration().setProperty("corsfilter.easyrest-test.allowedOrigins", "https://origin.serviceGroup");

            given()
                    .header("Origin", "https://invalid-origin")
                    .when()
                    .get(https("/testGet?firstname={firstname}"), "Yannick")
                    .then()
                    .statusCode(403);

            given()
                    .header("Origin", "https://origin.serviceGroup")
                    .when()
                    .get(https("/testGet?firstname={firstname}"), "Yannick")
                    .then()
                    .statusCode(200);

            configurationService.getConfiguration().clearProperty("corsfilter.easyrest-test.allowedOrigins");
        } finally {
            restoreConfig("corsfilter.default.allowedOrigins",     originalDefault);
            restoreConfig("corsfilter.easyrest.allowedOrigins",    originalEasyRest);
            restoreConfig("corsfilter.easyrest-test.allowedOrigins", originalEasyRestGroup);
        }
    }

    private static boolean isServerOfTestTenant() {
        try {
            return when().get(https("/noSuchService")).asString().startsWith("Service not found");
        } catch (final Exception e) {
            LOG.debug("No answer from the server", e);
            return false;
        }
    }

    /** Address of a service of the web application that runs with the tenant of the tests */
    private static String https(final String path) {
        return server("https", "embeddedserver.ssl.port") + Config.getParameter("easyrest.webroot") + path;
    }

    private static String http(final String path) {
        return server("http", "embeddedserver.http.port") + Config.getParameter("easyrest.webroot") + path;
    }

    private static String server(final String protocol, final String port) {
        return protocol + "://localhost:" + Config.getParameter(port);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private void restoreConfig(final String key, final String originalValue) {
        if (originalValue == null) {
            configurationService.getConfiguration().clearProperty(key);
        } else {
            configurationService.getConfiguration().setProperty(key, originalValue);
        }
    }

    private String authenticateWithJwt() {
        final Map<String, String> claims = new HashMap<>();
        claims.put("uid", USERNAME);
        claims.put("catalogversions", "[100, 200]");
        final EasyJwt jwt = easyLoginService.authenticateAndGenerateJwt(USERNAME, PASSWORD, claims);
        return jwt.getToken();
    }

    private File uploadFile() {
        try {
            final File file = tempDir.resolve("test-easyrest_" + UUID.randomUUID() + ".txt").toFile();
            try (FileWriter fw = new FileWriter(file)) {
                fw.write("This is the content of the file");
            }
            return file;
        } catch (IOException e) {
            LOG.error("Error creating file", e);
            return null;
        }
    }
}

