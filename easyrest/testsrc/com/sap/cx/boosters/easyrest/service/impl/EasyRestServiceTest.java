/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service.impl;

import static org.hamcrest.Matchers.equalTo;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Resource;

import org.junit.Before;
import org.junit.Test;

import com.sap.cx.boosters.easyrest.service.EasyRestService;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import static io.restassured.RestAssured.*;
import static org.hamcrest.Matchers.*;


@UnitTest
public class EasyRestServiceTest extends ServicelayerBaseTest
{
	@Resource
	private EasyRestService easyRestService;
	@Resource
	private FlexibleSearchService flexibleSearchService;

	@Before
	public void setUp() throws Exception
	{
		RestAssured.useRelaxedHTTPSValidation();
	}
	
 	@Test public void
	test_valid_get() {
		when()
            .get("https://localhost:9002/easyrest/testGet?firstname={firstname}", "Yannick")
        .then()
        	.body(equalTo("hello Yannick"))
            .statusCode(200);
	}
 
	@Test public void
	test_service_not_found() {
		when()
            .get("http://localhost:9001/easyrest/testGet2")
        .then()
            .body(equalTo("Service not found"))
            .statusCode(404);
	}
	
	@Test public void
	test_should_be_secured() {
		when()
            .get("http://localhost:9001/easyrest/testGet")
        .then()
            .body(equalTo("Should be secured"))
            .statusCode(400);
	}
	
	@Test public void
	test_invalid_method() {
		when()
            .get("http://localhost:9001/easyrest/testPostJSON")
        .then()
            .body(equalTo("Invalid method"))
            .statusCode(404);
	}	
	
 	@Test public void
	test_path_parameters() {
		when()
            .get("https://localhost:9002/easyrest/testPathParameters/{firstname}/{lastname}", "Yannick", "Robin")
        .then()
        	.body(equalTo("hello Yannick Robin"))
            .statusCode(200);
	}	
	
	@Test public void
	test_valid_post_json() {
		Map<String,String> customer = new HashMap<>();
		customer.put("firstname", "Yannick");
		customer.put("lastname", "Robin");
		
		given()
			.contentType(ContentType.JSON)
			.body(customer)
		.when()
            .post("https://localhost:9002/easyrest/testPostJSON")
        .then()
        	.body(equalTo("hello Yannick"))
            .statusCode(200);
	}
	
	@Test public void
	test_valid_post_form() {		
		given()
			.contentType(ContentType.URLENC)
			.formParam("firstname", "Yannick")
			.formParam("lastname", "Robin")
		.when()
            .post("https://localhost:9002/easyrest/testPostForm")
        .then()
        	.body(equalTo("hello Yannick"))
            .statusCode(200);
	}	


	@Test public void
	test_invalid_content_type() {
		Map<String,String> customer = new HashMap<>();
		customer.put("firstname", "Yannick");
		customer.put("lastname", "Robin");
		
		given()
			.contentType(ContentType.URLENC)
		.when()
            .post("https://localhost:9002/easyrest/testPostJSON")
        .then()
        	.body(equalTo("Invalid content type"))
            .statusCode(400);
	}
	
	@Test public void
	test_invalid_json_format() {
		String invalidJSON = "{\"firstname\":\"Yannick\", \"lastname\":\"Robin}";
		
		given()
			.contentType(ContentType.JSON)
			.body(invalidJSON)
		.when()
            .post("https://localhost:9002/easyrest/testPostJSON")
        .then()
        	.body(equalTo("Invalid JSON format"))
            .statusCode(400);
	}
	
	@Test public void
	test_not_authenticated() {
		when()
            .get("https://localhost:9002/easyrest/testOAuth?firstname=Yannick")
        .then()
        	.body(equalTo("Not authenticated"))
            .statusCode(401);
	}
	
	@Test public void
	test_oauth_get_token() {
		given()
			.contentType(ContentType.URLENC)
			.formParam("client_id", "easyrest")
			.formParam("client_secret", "123456")
			.formParam("grant_type","password")
			.formParam("username","admin")
			.formParam("password","nimda")
		.when()
            .post("https://localhost:9002/authorizationserver/oauth/token")
        .then()
        	.body("access_token", not(isEmptyOrNullString()))
            .statusCode(200);
	}
	
	@Test public void
	test_valid_oauth() {
		Response response =
		given()
			.contentType(ContentType.URLENC)
			.formParam("client_id", "easyrest")
			.formParam("client_secret", "123456")
			.formParam("grant_type","password")
			.formParam("username","admin")
			.formParam("password","nimda")
		.when()
            .post("https://localhost:9002/authorizationserver/oauth/token");
		
		String accessToken = response.path("access_token");
	
		given()
			.auth().preemptive().oauth2(accessToken).
		when()
        	.get("https://localhost:9002/easyrest/testOAuth?firstname=Yannick")
    	.then()
    		.body(equalTo("hello Yannick"))
    		.statusCode(200);  
	}

	@Test public void
	test_get_current_user() {
		Response response =
		given()
			.contentType(ContentType.URLENC)
			.formParam("client_id", "easyrest")
			.formParam("client_secret", "123456")
			.formParam("grant_type","password")
			.formParam("username","admin")
			.formParam("password","nimda")
		.when()
            .post("https://localhost:9002/authorizationserver/oauth/token");
		
		String accessToken = response.path("access_token");
	
		given()
			.auth().preemptive().oauth2(accessToken).
		when()
        	.get("https://localhost:9002/easyrest/getcurrentuser")
    	.then()
    		.body(equalTo("Current user name: Administrator"))
    		.statusCode(200);  
	}
	
 	@Test public void
	test_headers() {
		when()
            .get("https://localhost:9002/easyrest/testHeaders")
        .then()
        	.header("key","value");
	}	
	
	@Test public void
	test_flexible_search() {
		Map<String,String> query = new HashMap<>();
		query.put("query", "SELECT {pk} FROM {PRODUCT}");
		
		given()
			.contentType(ContentType.JSON)
			.body(query)
		.when()
            .post("https://localhost:9002/easyrest/flexsearchtotalcount")
        .then()
        	.body(equalTo("0"))
            .statusCode(200);
	}

	@Test public void
	test_basic_auth() {
		when()
				.get("https://localhost:9002/easyrest/testBasicAuth")
				.then()
				.body(equalTo("Not authenticated"))
				.statusCode(401);
	}

	@Test public void
	test_jwt_auth() {
		when()
				.get("https://localhost:9002/easyrest/testJwtAuth")
				.then()
				.body(equalTo("Not authenticated"))
				.statusCode(401);
	}

	@Test public void
	test_no_auth() {
		when()
				.get("https://localhost:9002/easyrest/testNoAuth")
				.then()
				.body(equalTo("Not authenticated"))
				.statusCode(401);
	}
}
