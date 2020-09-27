/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.service.impl;

import static org.hamcrest.Matchers.containsString;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Resource;

import org.junit.Before;
import org.junit.Test;

import com.sap.cx.boosters.webhook.service.WebhookService;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import static io.restassured.RestAssured.*;
import static org.hamcrest.Matchers.*;


@UnitTest
public class WebhookServiceTest extends ServicelayerBaseTest
{
	@Resource
	private WebhookService webhookService;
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
            .get("https://localhost:9002/webhook/testGet?firstname={firstname}", "Yannick")
        .then()
        	.body(containsString("hello Yannick"))
            .statusCode(200);
	}
 
	@Test public void
	test_webhook_not_found() {
		when()
            .get("http://localhost:9001/webhook/testGet2")
        .then()
            .body(containsString("Webhook not found"))
            .statusCode(404);
	}
	
	@Test public void
	test_should_be_secured() {
		when()
            .get("http://localhost:9001/webhook/testGet")
        .then()
            .body(containsString("Should be secured"))
            .statusCode(400);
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
            .post("https://localhost:9002/webhook/testPostJSON")
        .then()
        	.body(containsString("hello Yannick"))
            .statusCode(200);
	}
	
	@Test public void
	test_valid_post_form() {		
		given()
			.contentType(ContentType.URLENC)
			.formParam("firstname", "Yannick")
			.formParam("lastname", "Robin")
		.when()
            .post("https://localhost:9002/webhook/testPostForm")
        .then()
        	.body(containsString("hello Yannick"))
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
            .post("https://localhost:9002/webhook/testPostJSON")
        .then()
        	.body(containsString("Invalid content type"))
            .statusCode(400);
	}
	
	@Test public void
	test_invalid_json_format() {
		String invalidJSON = "{\"firstname\":\"Yannick\", \"lastname\":\"Robin}";
		
		given()
			.contentType(ContentType.JSON)
			.body(invalidJSON)
		.when()
            .post("https://localhost:9002/webhook/testPostJSON")
        .then()
        	.body(containsString("Invalid JSON format"))
            .statusCode(400);
	}
	
	@Test public void
	test_not_authenticated() {
		when()
            .get("https://localhost:9002/webhook/testOAuth?firstname=Yannick")
        .then()
        	.body(containsString("Not authenticated"))
            .statusCode(401);
	}
	
	@Test public void
	test_oauth_get_token() {
		given()
			.contentType(ContentType.URLENC)
			.formParam("client_id", "webhook")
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
			.formParam("client_id", "webhook")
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
        	.get("https://localhost:9002/webhook/testOAuth?firstname=Yannick")
    	.then()
    		.body(containsString("hello Yannick"))
    		.statusCode(200);  
	}

	@Test public void
	test_get_current_user() {
		Response response =
		given()
			.contentType(ContentType.URLENC)
			.formParam("client_id", "webhook")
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
        	.get("https://localhost:9002/webhook/getcurrentuser")
    	.then()
    		.body(containsString("Admin"))
    		.statusCode(200);  
	}
	
}
