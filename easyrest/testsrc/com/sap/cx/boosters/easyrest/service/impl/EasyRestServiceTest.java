/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service.impl;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTCreator;
import com.auth0.jwt.algorithms.Algorithm;
import com.sap.cx.boosters.easyrest.util.security.JwtUtil;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.impex.jalo.ImpExException;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.webservicescommons.model.OAuthClientDetailsModel;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.apache.commons.lang3.RandomStringUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.springframework.http.HttpHeaders;

import javax.annotation.Resource;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static junit.framework.TestCase.assertNotNull;
import static junit.framework.TestCase.fail;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.isEmptyOrNullString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;

@IntegrationTest
public class EasyRestServiceTest extends ServicelayerBaseTest {

    @Resource
    private FlexibleSearchService flexibleSearchService;
    @Resource
    private ConfigurationService configurationService;
    @Resource
    private UserService userService;

    @Resource
    private ModelService modelService;

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    private String clientId;

    private String clientSecret;

    private String username;

    private String password;

    @Before
    public void setUp() {
        RestAssured.useRelaxedHTTPSValidation();
        createUser();
        createOAuthClient();
    }

    private void createOAuthClient() {
        clientId = RandomStringUtils.randomAlphanumeric(5);
        clientSecret = RandomStringUtils.randomAlphanumeric(10);
        OAuthClientDetailsModel oAuthClientDetails = modelService.create(OAuthClientDetailsModel.class);
        oAuthClientDetails.setClientId(clientId);

        try {
            oAuthClientDetails = flexibleSearchService.getModelByExample(oAuthClientDetails);
        } catch (Exception exception) {
            // Ignore exception
        }
        oAuthClientDetails.setClientSecret(clientSecret);
        oAuthClientDetails.setResourceIds(Collections.singleton("hybris"));
        oAuthClientDetails.setScope(Collections.singleton("basic"));
        oAuthClientDetails.setAuthorizedGrantTypes(Collections.singleton("password"));
        oAuthClientDetails.setAuthorities(Collections.singleton("ROLE_EASY_REST"));
        modelService.save(oAuthClientDetails);
    }

    private void createUser() {
        username = RandomStringUtils.randomAlphanumeric(5);
        EmployeeModel employee = modelService.create(EmployeeModel.class);
        employee.setUid(username);
        try {
            employee = flexibleSearchService.getModelByExample(employee);
        } catch (Exception exception) {
            // Ignore exception
        }
        employee.setLoginDisabled(false);
        employee.setGroups(Collections.singleton(userService.getAdminUserGroup()));
        modelService.save(employee);
        password = RandomStringUtils.randomAlphanumeric(10);
        userService.setPasswordWithDefaultEncoding(employee, password);
    }

    @After
    public void tearDown() {
        try {
            OAuthClientDetailsModel oAuthClientDetails = new OAuthClientDetailsModel();
            oAuthClientDetails.setClientId(clientId);
            oAuthClientDetails = flexibleSearchService.getModelByExample(oAuthClientDetails);
            modelService.remove(oAuthClientDetails);
        } catch (Exception ex) {
            // Ignore error
        }

        try {
            EmployeeModel employee = new EmployeeModel();
            employee.setUid(username);
            employee = flexibleSearchService.getModelByExample(employee);
            modelService.remove(employee);
        } catch (Exception ex) {
            // Ignore error
        }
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
                .formParam("client_id", clientId)
                .formParam("client_secret", clientSecret)
                .formParam("grant_type", "password")
                .formParam("username", username)
                .formParam("password", password)
                .when()
                .post("https://localhost:9002/authorizationserver_junit/oauth/token")
                .then()
                .body("access_token", not(isEmptyOrNullString()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .statusCode(200);
    }

    @Test
    public void
    test_valid_oauth() {
        Response response =
                given()
                        .contentType(ContentType.URLENC)
                        .formParam("client_id", clientId)
                        .formParam("client_secret", clientSecret)
                        .formParam("grant_type", "password")
                        .formParam("username", username)
                        .formParam("password", password)
                        .when()
                        .post("https://localhost:9002/authorizationserver_junit/oauth/token");

        String accessToken = response.path("access_token");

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
                        .formParam("client_id", clientId)
                        .formParam("client_secret", clientSecret)
                        .formParam("grant_type", "password")
                        .formParam("username", username)
                        .formParam("password", password)
                        .when()
                        .post("https://localhost:9002/authorizationserver_junit/oauth/token");

        String accessToken = response.path("access_token");

        given()
                .auth().preemptive().oauth2(accessToken).
                when()
                .get("https://localhost:9002/easyrest_junit/testGetCurrentUser")
                .then()
                .body(equalTo("Current user name: Administrator"))
                .statusCode(200);
    }

    @Test
    public void
    test_headers_response() {
        when()
                .get("https://localhost:9002/easyrest_junit/testHeadersResponse")
                .then()
                .header("key", "value");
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
                .basic(username, password)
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

        try {
            String jwtToken = createJwtToken(false);
            assertNotNull(jwtToken);

            given()
                    .header("Authorization", "Bearer " + jwtToken)
                    .when()
                    .get("https://localhost:9002/easyrest_junit/testJwtAuth?firstname={firstname}", "Yannick")
                    .then()
                    .body(equalTo("hello Yannick"))
                    .statusCode(200);


        } catch (IOException e) {
            e.printStackTrace();
            fail();
        }
    }

    @Test
    public void test_jwt_auth_expired() {
        when()
                .get("https://localhost:9002/easyrest_junit/testJwtAuth")
                .then()
                .body(equalTo("{\"message\":\"JWT Token Required\"}"))
                .statusCode(401);

        try {
            String jwtToken = createJwtToken(true);
            assertNotNull(jwtToken);

            given()
                    .header("Authorization", "Bearer " + jwtToken)
                    .when()
                    .get("https://localhost:9002/easyrest_junit/testJwtAuth?firstname={firstname}", "Yannick")
                    .then()
                    .body(equalTo("{\"message\":\"Token expired!\"}"))
                    .statusCode(401);


        } catch (IOException e) {
            e.printStackTrace();
            fail();
        }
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
        Response response = when().get("https://localhost:9002/easyrest_junit/testCacheTTL");
        String body = response.body().asString();

        try {
            //More than 5 sec defaultTTL
            Thread.sleep(6000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        when()
                .get("https://localhost:9002/easyrest_junit/testCacheTTL")
                .then()
                .body(startsWith("Date:"))
                .body(not(equalTo(body)));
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
    public void test_stream() throws ImpExException {

        Response response = when().get("https://localhost:9002/easyrest_junit/testStream?media={mediaCode}", "test_stream_00000001");
        try {
            final byte[] fileContent = response.asInputStream().readAllBytes();
            when()
                    .get("https://localhost:9002/easyrest_junit/testStream?media={mediaCode}", "test_stream_00000001")
                    .then()
                    .statusCode(200)
                    .body(equalTo(new String(fileContent)))
                    .header("content-type", startsWith("image/png"))
                    .header("content-length", String.valueOf(fileContent.length));

        } catch (IOException e) {
            e.printStackTrace();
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


    private String createJwtToken(boolean expired) throws IOException {
        final String privateKeyPath = configurationService.getConfiguration().getString("easyrest.jwt.private.key", "");
        final String publicKeyPath = configurationService.getConfiguration().getString("easyrest.jwt.public.key", "");
        final String algorithm = configurationService.getConfiguration().getString("easyrest.jwt.algorithm", "RSA");
        final int expirySeconds = 86400;

        final PublicKey pubKey = JwtUtil.readPublicKeyFromFile(publicKeyPath, algorithm);

        final PrivateKey priKey = JwtUtil.readPrivateKeyFromFile(privateKeyPath, algorithm);

        if (priKey != null && pubKey != null) {
            final Algorithm rsa512 = Algorithm.RSA512((RSAPublicKey) pubKey, (RSAPrivateKey) priKey);
            final JWTCreator.Builder builder = JWT.create().withIssuer("easy");
            for (final Map.Entry<String, String> claim : getUserClaims((EmployeeModel) userService.getUserForUID(username)).entrySet()) {
                builder.withClaim(claim.getKey(), claim.getValue());
            }
            builder.withIssuedAt(Calendar.getInstance().getTime());
            final Date now = new Date();
            final Calendar c = Calendar.getInstance();
            c.setTime(now);
            if (expired) {
                c.add(Calendar.SECOND, -expirySeconds);
            } else {
                c.add(Calendar.SECOND, expirySeconds);
            }
            builder.withExpiresAt(c.getTime());
            return builder.sign(rsa512);
        }
        return null;
    }

    private Map<String, String> getUserClaims(final EmployeeModel employeeModel) {
        final Map<String, String> claims = new HashMap<>();
        claims.put("uid", employeeModel.getUid());
        return claims;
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
            e.printStackTrace();
        }
        return file;
    }
}

