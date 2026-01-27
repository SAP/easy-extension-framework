/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service.impl;

import com.sap.cx.boosters.easy.core.auth.jwt.EasyLoginService;
import com.sap.cx.boosters.easy.core.auth.jwt.utils.EasyJwt;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.slf4j.Logger;
import org.springframework.http.HttpHeaders;

import jakarta.annotation.Resource;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static junit.framework.TestCase.assertNotNull;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.*;

@IntegrationTest
public class EasyRestServiceTest extends ServicelayerBaseTest {

    private static final Logger LOG = org.slf4j.LoggerFactory.getLogger(EasyRestServiceTest.class);

    @Resource
    private ConfigurationService configurationService;

    @Resource
    private EasyLoginService easyLoginService;

    public static final String USERNAME = UUID.randomUUID().toString();

    public static final String PASSWORD = UUID.randomUUID().toString();

    public static final String CLIENT_ID = UUID.randomUUID().toString();

    public static final String CLIENT_SECRET = UUID.randomUUID().toString();

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    @Before
    public void setUp() {
        RestAssured.useRelaxedHTTPSValidation();
    }

    @Test
    public void
    test_valid_get() {
        when()
                .get("https://localhost:9002/easyrest_junit/testGet?firstname={firstname}", "Yannick")
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    @Test
    public void
    test_service_not_found() {
        when()
                .get("http://localhost:9001/easyrest_junit/testGet2")
                .then()
                .body(startsWith("Service not found"))
                .statusCode(404);
    }

    @Test
    public void
    test_should_be_secured() {
        when()
                .get("http://localhost:9001/easyrest_junit/testGet")
                .then()
                .body(equalTo("Should be secured"))
                .statusCode(400);
    }

    @Test
    public void
    test_invalid_method() {
        when()
                .get("http://localhost:9001/easyrest_junit/testPostJSON")
                .then()
                .body(equalTo("Invalid method"))
                .statusCode(404);
    }

    @Test
    public void
    test_valid_post_json() {
        Map<String, String> customer = new HashMap<>();
        customer.put("firstname", "Yannick");
        customer.put("lastname", "Robin");

        given()
                .contentType(ContentType.JSON)
                .body(customer)
                .when()
                .post("https://localhost:9002/easyrest_junit/testPostJSON")
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    @Test
    public void
    test_valid_post_form() {
        given()
                .contentType(ContentType.URLENC)
                .formParam("firstname", "Yannick")
                .formParam("lastname", "Robin")
                .when()
                .post("https://localhost:9002/easyrest_junit/testPostForm")
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    @Test
    public void
    test_valid_post_form_csrf_token() {
        String uuid = "961cb5b1-292a-45e7-a579-49cb96541c88";
        given()
                .cookie("XSRF-TOKEN", uuid)
                .contentType(ContentType.URLENC)
                .formParam("firstname", "Yannick")
                .formParam("lastname", "Robin")
                .formParam("_csrf", uuid)
                .when()
                .post("https://localhost:9002/easyrest_junit/testPostFormCSRF")
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    @Test
    public void
    test_invalid_post_form_csrf_token_mismatch() {
        String uuid = "961cb5b1-292a-45e7-a579-49cb96541c88";
        given()
                .cookie("XSRF-TOKEN", uuid)
                .contentType(ContentType.URLENC)
                .formParam("firstname", "Yannick")
                .formParam("lastname", "Robin")
                .formParam("_csrf", "1234abcd-0000-1111-2222-1234567890ab")
                .when()
                .post("https://localhost:9002/easyrest_junit/testPostFormCSRF")
                .then()
                .body(equalTo("Invalid CSRF token"))
                .statusCode(403);
    }

    @Test
    public void
    test_invalid_content_type() {
        given()
                .contentType(ContentType.URLENC)
                .when()
                .post("https://localhost:9002/easyrest_junit/testPostJSON")
                .then()
                .body(equalTo("Invalid content type"))
                .statusCode(400);
    }

    @Test
    public void
    test_invalid_json_format() {
        String invalidJSON = "{\"firstname\":\"Yannick\", \"lastname\":\"Robin}";

        given()
                .contentType(ContentType.JSON)
                .body(invalidJSON)
                .when()
                .post("https://localhost:9002/easyrest_junit/testPostJSON")
                .then()
                .body(equalTo("Invalid JSON format"))
                .statusCode(400);
    }

    @Test
    public void
    test_not_authenticated() {
        when()
                .get("https://localhost:9002/easyrest_junit/testOAuth?firstname=Yannick")
                .then()
                .statusCode(401);
    }

    @Test
    public void
    test_oauth_get_token() {
        given()
                .contentType(ContentType.URLENC)
                .formParam("client_id", CLIENT_ID)
                .formParam("client_secret", CLIENT_SECRET)
                .formParam("grant_type", "password")
                .formParam("username", USERNAME)
                .formParam("password", PASSWORD)
                .when()
                .post("https://localhost:9002/authorizationserver_junit/oauth/token")
                .then()
                .body("access_token", not(emptyOrNullString()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .statusCode(200);
    }

    @Test
    public void
    test_valid_oauth() {
        Response response =
                given()
                        .contentType(ContentType.URLENC)
                        .formParam("client_id", CLIENT_ID)
                        .formParam("client_secret", CLIENT_SECRET)
                        .formParam("grant_type", "password")
                        .formParam("username", USERNAME)
                        .formParam("password", PASSWORD)
                        .when()
                        .post("https://localhost:9002/authorizationserver_junit/oauth/token");

        String accessToken = response.path("access_token");
        assertNotNull(accessToken);
        given()
                .auth().preemptive().oauth2(accessToken).
                when()
                .get("https://localhost:9002/easyrest_junit/testOAuth?firstname=Yannick")
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    @Test
    public void
    test_path_parameters() {
        when()
                .get("https://localhost:9002/easyrest_junit/testPathParameters/{firstname}/{lastname}", "Yannick", "Robin")
                .then()
                .body(equalTo("hello Yannick Robin"))
                .statusCode(200);
    }

    @Test
    public void
    test_get_parametersValues() {
        when()
                .get("https://localhost:9002/easyrest_junit/testGetParametersValues?name={name1}&name={name2}", "Yannick", "Robin")
                .then()
                .body(equalTo("hello Yannick Robin"))
                .statusCode(200);
    }

    @Test
    public void
    test_post_form_parametersValues() {
        given()
                .contentType(ContentType.URLENC)
                .formParam("name", "Yannick")
                .formParam("name", "Robin")
                .when()
                .post("https://localhost:9002/easyrest_junit/testPostFormParametersValues")
                .then()
                .body(equalTo("hello Yannick Robin"))
                .statusCode(200);
    }

    @Test
    public void
    test_get_current_user() {
        Response response =
                given()
                        .contentType(ContentType.URLENC)
                        .formParam("client_id", CLIENT_ID)
                        .formParam("client_secret", CLIENT_SECRET)
                        .formParam("grant_type", "password")
                        .formParam("username", USERNAME)
                        .formParam("password", PASSWORD)
                        .when()
                        .post("https://localhost:9002/authorizationserver_junit/oauth/token");

        String accessToken = response.path("access_token");
        assertNotNull(accessToken);
        given()
                .auth().preemptive().oauth2(accessToken).
                when()
                .get("https://localhost:9002/easyrest_junit/testGetCurrentUser")
                .then()
                .body(equalTo("Current user name: " + USERNAME))
                .statusCode(200);
    }

    @Test
    public void
    test_headers_response() {
        String testHeader = "key";
        when()
                .get("https://localhost:9002/easyrest_junit/testHeadersResponse")
                .then()
                .header(testHeader, "value");
    }

    @Test
    public void
    test_headers_parameters() {
        given()
                .header("key", "value")
                .when()
                .get("https://localhost:9002/easyrest_junit/testHeadersParameters")
                .then()
                .body(equalTo("key: value"));
    }

    @Test
    public void
    test_flexible_search() {
        Map<String, String> query = new HashMap<>();
        query.put("query", "SELECT {pk} FROM {PRODUCT}");

        given()
                .contentType(ContentType.JSON)
                .body(query)
                .when()
                .post("https://localhost:9002/easyrest_junit/testFlexsearchtotalcount")
                .then()
                .body(equalTo("0"))
                .statusCode(200);
    }

    @Test
    public void
    test_basic_auth() {
        when()
                .get("https://localhost:9002/easyrest_junit/testBasicAuth?firstname={firstname}", "Yannick")
                .then()
                .body(equalTo("{\"message\":\"Basic Auth Required\"}"))
                .statusCode(401);

        given()
                .auth()
                .preemptive()
                .basic(USERNAME, PASSWORD)
                .when()
                .get("https://localhost:9002/easyrest_junit/testBasicAuth?firstname={firstname}", "Yannick")
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    @Test
    public void test_jwt_auth() {

        when()
                .get("https://localhost:9002/easyrest_junit/testJwtAuth")
                .then()
                .body(equalTo("{\"message\":\"JWT Token Required\"}"))
                .statusCode(401);

        String jwtToken = authenticateWithJwt();
        assertNotNull(jwtToken);

        given()
                .header("Authorization", "Bearer " + jwtToken)
                .when()
                .get("https://localhost:9002/easyrest_junit/testJwtAuth?firstname={firstname}", "Yannick")
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    @Test
    public void test_jwt_auth_expired() {

        // Step 1: Verify no token returns 401
        when()
                .get("https://localhost:9002/easyrest_junit/testJwtAuth")
                .then()
                .body(equalTo("{\"message\":\"JWT Token Required\"}"))
                .statusCode(401);

        // Step 2: Temporarily set JWT expiry to 1 second
        String originalExpiry = configurationService.getConfiguration().getString("easycore.jwt.token.expiry");
        configurationService.getConfiguration().setProperty("easycore.jwt.token.expiry", "1");

        // Step 3: Generate JWT token
        String jwtToken = authenticateWithJwt();
        configurationService.getConfiguration().setProperty("easycore.jwt.token.expiry", originalExpiry);
        assertNotNull(jwtToken);

        await()
                .atMost(10, TimeUnit.SECONDS)
                .pollInterval(1, TimeUnit.SECONDS)
                .untilAsserted(() -> given()
                        .header("Authorization", "Bearer " + jwtToken)
                        .when()
                        .get("https://localhost:9002/easyrest_junit/testJwtAuth?firstname={firstname}", "Yannick")
                        .then()
                        .body(equalTo("{\"message\":\"Token expired\"}"))
                        .statusCode(401));
    }

    @Test
    public void test_jwt_logout() {

        String jwtToken = authenticateWithJwt();
        assertNotNull(jwtToken);

        easyLoginService.addJwtToBlacklist(jwtToken);

        given()
                .header("Authorization", "Bearer " + jwtToken)
                .when()
                .get("https://localhost:9002/easyrest_junit/testJwtAuth?firstname={firstname}", "Yannick")
                .then()
                .body(equalTo("{\"message\":\"Invalid token\"}"))
                .statusCode(401);
    }

    @Test
    public void
    test_no_auth() {
        when()
                .get("https://localhost:9002/easyrest_junit/testNoAuth?firstname={firstname}", "Yannick")
                .then()
                .body(equalTo("hello Yannick"))
                .statusCode(200);
    }

    @Test
    public void
    test_cache_control() {
        when()
                .get("https://localhost:9002/easyrest_junit/testCacheControl")
                .then()
                .body(startsWith("Date:"))
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600");
    }

    @Test
    public void
    test_cache_ttl() {
        Response response = when().get("https://localhost:9002/easyrest_junit/testCacheTTL");
        String body = response.body().asString();

        when()
                .get("https://localhost:9002/easyrest_junit/testCacheTTL")
                .then()
                .body(startsWith("Date:"))
                .body(equalTo(body));
    }

    @Test
    public void
    test_cache_over_ttl() {
        Response initialResponse = when().get("https://localhost:9002/easyrest_junit/testCacheTTL");
        String initialBody = initialResponse.body().asString();

        await()
                .atMost(6, TimeUnit.SECONDS)
                .pollInterval(1, TimeUnit.SECONDS)
                .untilAsserted(() -> when()
                        .get("https://localhost:9002/easyrest_junit/testCacheTTL")
                        .then()
                        .body(startsWith("Date:"))
                        .body(not(equalTo(initialBody))));
    }

    @Test
    public void
    test_file_upload() {
        File file = uploadFile();

        given().multiPart("file", file, "text/plain")
                .when().post("https://localhost:9002/easyrest_junit/testFileupload")
                .then()
                .statusCode(200)
                .body(startsWith(file.getName()));

    }

    @Test
    public void test_stream() {

        Response response = when().get("https://localhost:9002/easyrest_junit/testStream?media={mediaCode}", "test_stream_00000001");
        final byte[] fileContent;
        try (InputStream inputStream = response.asInputStream()) {
            fileContent = inputStream.readAllBytes();
            when()
                    .get("https://localhost:9002/easyrest_junit/testStream?media={mediaCode}", "test_stream_00000001")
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
    public void
    test_create_media() {
        File file = uploadFile();

        given().multiPart("file", file, "text/plain")
                .when().post("https://localhost:9002/easyrest_junit/testCreatemedia")
                .then()
                .statusCode(200)
                .body(equalTo("OK"));

    }

    @Test
    public void
    test_cors_fallback() {
        //Get original cors settings
        String originalDefault = configurationService.getConfiguration().getString("corsfilter.default.allowedOrigins");
        String originalEasyRest = configurationService.getConfiguration().getString("corsfilter.easyrest_junit.allowedOrigins");
        String originalEasyRestGroup = configurationService.getConfiguration().getString("corsfilter.easyrest_junit-test.allowedOrigins");
        try {
            //Initial Setup
            configurationService.getConfiguration().setProperty("corsfilter.default.allowedOrigins","https://origin.default");
            configurationService.getConfiguration().setProperty("corsfilter.easyrest_junit.allowedOrigins","https://origin.easyRest");
            configurationService.getConfiguration().setProperty("corsfilter.easyrest_junit-test.allowedOrigins","https://origin.serviceGroup");

            //Blocked with invalid origin
            given()
                .header("Origin","https://invalid-origin")
            .when()
                .get("https://localhost:9002/easyrest_junit/testGet?firstname={firstname}", "Yannick")
            .then()
                .statusCode(403);

            //Allowed with ServiceGroup origin
            given()
                    .header("Origin","https://origin.serviceGroup")
            .when()
                    .get("https://localhost:9002/easyrest_junit/testGet?firstname={firstname}", "Yannick")
            .then()
                    .statusCode(200);

            //Fallback to EasyRest Level
            configurationService.getConfiguration().setProperty("corsfilter.easyrest_junit-test.allowedOrigins",null);


        } finally {
            //Restore original setting (avoid interferences with other test?)
            configurationService.getConfiguration().setProperty("corsfilter.default.allowedOrigins",originalDefault);
            configurationService.getConfiguration().setProperty("corsfilter.easyrest_junit.allowedOrigins",originalEasyRest);
            configurationService.getConfiguration().setProperty("corsfilter.easyrest_junit-test.allowedOrigins",originalEasyRestGroup);
        }
    }


    private String authenticateWithJwt() {
        Map<String, String> claims = new HashMap<>();
        claims.put("uid", USERNAME);
        claims.put("catalogversions", "[100, 200]");
        EasyJwt jwt = easyLoginService.authenticateAndGenerateJwt(USERNAME, PASSWORD, claims);
        return jwt.getToken();
    }

    private File uploadFile() {
        File file = null;
        try {
            final UUID uuid = UUID.randomUUID();
            file = tempFolder.newFile("test-easyrest_" + uuid + ".txt");
            FileWriter fw = new FileWriter(file);
            fw.write("This is the content of the file");
            fw.close();
        } catch (IOException e) {
            LOG.error("Error creating file", e);
        }
        return file;
    }
}

