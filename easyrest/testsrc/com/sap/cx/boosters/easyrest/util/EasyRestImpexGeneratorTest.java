/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.util;

import com.sap.cx.boosters.easyrest.enums.*;
import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.util.impex.EasyRestImpexGenerator;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.UserGroupModel;
import org.apache.commons.lang3.StringUtils;
import org.junit.Test;
import org.junit.Before;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;


@UnitTest
public class EasyRestImpexGeneratorTest
{
	EasyRestBuilder easyRestBuilder;

	@Before
	public void setUp() {
		easyRestBuilder = new EasyRestBuilder();
	}

	@Test
	public void testEasyRestServiceExport()
	{
		// Prepare test data
		final String sampleImpex = "INSERT_UPDATE EasyRest; Name[unique = true]; Path; SSL; CSRF; Method(code); Format(code); ContentType(code); AuthenticationMethod(code); Secret; SpringBean; Script; CacheControl(code); CacheControlMaxAge; CacheTTL; SwaggerSummary; SwaggerParameters; SwaggerRequestBody; SwaggerResponses;\n"
				+ "; test; /test; true; false; GET; FORM; JSON; NONE; test secret; testSpring; return 'OK'; NO_CACHE; 1000; 0; test summary; {1}; {2}; {3};";

		easyRestBuilder.withAuthenticationMethod(AuthenticationMethod.NONE)
				.withCacheControl(CacheControl.NO_CACHE)
				.withCacheControlMaxAge(1000)
				.withCacheTTL(0)
				.withContentType(ResponseContentType.JSON)
				.withCSRF(false)
				.withFormat(RequestDataFormat.FORM)
				.withMethod(HTTPMethods.GET)
				.withName("test")
				.withPath("/test")
				.withScript("return 'OK'")
				.withSecret("test secret")
				.withSpringBean("testSpring")
				.withSsl(true)
				.withSwaggerDescription("{0}")
				.withSwaggerParameters("{1}")
				.withSwaggerRequestBody("{2}")
				.withSwaggerResponses("{3}")
				.withSwaggerDescription("test description")
				.withSwaggerSummary("test summary");

		final Collection<Object> data = new ArrayList<>();
		data.add(easyRestBuilder.build());

		final String generatedImpex = EasyRestImpexGenerator.generateImpex(data);
		assertEquals(sampleImpex, StringUtils.trim(generatedImpex));
	}

	@Test
	public void testEasyRestGroupExport()
	{
		// Prepare test data
		final String sampleImpex = """
                INSERT_UPDATE EasyRestGroup; Name[unique=true]; allowedAuthorities(uid);
                ; Test Group; test user;\s
                
                
                
                INSERT_UPDATE EasyRest; Name[unique = true]; Path; SSL; CSRF; Method(code); Format(code); ContentType(code); AuthenticationMethod(code); Secret; SpringBean; Script; CacheControl(code); CacheControlMaxAge; CacheTTL; SwaggerSummary; SwaggerParameters; SwaggerRequestBody; SwaggerResponses;
                ; test; /test; false; false; GET; ; JSON; NONE; test secret; testSpring; return 'OK'; ; ; ; ; ; ; ;\s
                
                
                
                UPDATE EasyRest; Name[unique=true]; easyRestGroup(Name);
                ; test; Test Group;""";

		UserGroupModel userGroup = new UserGroupModel();
		userGroup.setUid("test user");
		Set<UserGroupModel> userGroups = new HashSet<>();
		userGroups.add(userGroup);

		EasyRestGroupModel easyRestGroup = new EasyRestGroupModel();
		easyRestGroup.setName("Test Group");
		easyRestGroup.setAllowedAuthorities(userGroups);

		easyRestBuilder.withAuthenticationMethod(AuthenticationMethod.NONE)
				.withContentType(ResponseContentType.JSON)
				.withEasyRestGroup(easyRestGroup)
				.withMethod(HTTPMethods.GET)
				.withName("test")
				.withPath("/test")
				.withScript("return 'OK'")
				.withSecret("test secret")
				.withSpringBean("testSpring");
		Collection<EasyRestModel> easyRestServices = new ArrayList<>();
		easyRestServices.add(easyRestBuilder.build());
		easyRestGroup.setEasyRestServices(easyRestServices);

		final Collection<Object> data = new ArrayList<>();
		data.add(easyRestGroup);

		final String generatedImpex = EasyRestImpexGenerator.generateImpex(data);
		assertEquals(sampleImpex, StringUtils.trim(generatedImpex));
	}

	private static class EasyRestBuilder
	{
		private AuthenticationMethod authenticationMethod;
		private CacheControl cacheControl;
		private Integer cacheControlMaxAge;
		private Integer cacheTTL;
		private ResponseContentType contentType;
		private boolean csrf;
		private EasyRestGroupModel easyRestGroup;
		private RequestDataFormat format;
		private HTTPMethods method;
		private String name;
		private String path;
		private String script;
		private String secret;
		private String springBean;
		private boolean ssl;
		private String swaggerDescription;
		private String swaggerParameters;
		private String swaggerRequestBody;
		private String swaggerResponses;
		private String swaggerSummary;

		public EasyRestBuilder withAuthenticationMethod(final AuthenticationMethod authenticationMethod) {
			this.authenticationMethod = authenticationMethod;
			return this;
		}

		public EasyRestBuilder withCacheControl(final CacheControl cacheControl) {
			this.cacheControl = cacheControl;
			return this;
		}

		public EasyRestBuilder withCacheControlMaxAge(final Integer cacheControlMaxAge) {
			this.cacheControlMaxAge = cacheControlMaxAge;
			return this;
		}

		public EasyRestBuilder withCacheTTL(final Integer cacheTTL) {
			this.cacheTTL = cacheTTL;
			return this;
		}

		public EasyRestBuilder withContentType(final ResponseContentType contentType) {
			this.contentType = contentType;
			return this;
		}

		public EasyRestBuilder withCSRF(final boolean csrf) {
			this.csrf = csrf;
			return this;
		}

		public EasyRestBuilder withEasyRestGroup(final EasyRestGroupModel easyRestGroup) {
			this.easyRestGroup = easyRestGroup;
			return this;
		}

		public EasyRestBuilder withFormat(final RequestDataFormat format) {
			this.format = format;
			return this;
		}

		public EasyRestBuilder withMethod(final HTTPMethods method) {
			this.method = method;
			return this;
		}

		public EasyRestBuilder withName(final String name) {
			this.name = name;
			return this;
		}

		public EasyRestBuilder withPath(final String path) {
			this.path = path;
			return this;
		}

		public EasyRestBuilder withScript(final String script) {
			this.script = script;
			return this;
		}

		public EasyRestBuilder withSecret(final String secret) {
			this.secret = secret;
			return this;
		}

		public EasyRestBuilder withSpringBean(final String springBean) {
			this.springBean = springBean;
			return this;
		}

		public EasyRestBuilder withSsl(final boolean ssl) {
			this.ssl = ssl;
			return this;
		}

		public EasyRestBuilder withSwaggerDescription(final String swaggerDescription) {
			this.swaggerDescription = swaggerDescription;
			return this;
		}

		public EasyRestBuilder withSwaggerParameters(final String swaggerParameters) {
			this.swaggerParameters = swaggerParameters;
			return this;
		}

		public EasyRestBuilder withSwaggerRequestBody(final String swaggerRequestBody) {
			this.swaggerRequestBody = swaggerRequestBody;
			return this;
		}

		public EasyRestBuilder withSwaggerResponses(final String swaggerResponses) {
			this.swaggerResponses = swaggerResponses;
			return this;
		}

		public EasyRestBuilder withSwaggerSummary(final String swaggerSummary) {
			this.swaggerSummary = swaggerSummary;
			return this;
		}

		public EasyRestModel build() {
			final EasyRestModel easyRestModel = new EasyRestModel();

			easyRestModel.setAuthenticationMethod(authenticationMethod);
			easyRestModel.setCacheControl(cacheControl);
			easyRestModel.setCacheControlMaxAge(cacheControlMaxAge);
			easyRestModel.setCacheTTL(cacheTTL);
			easyRestModel.setContentType(contentType);
			easyRestModel.setCsrf(csrf);
			easyRestModel.setEasyRestGroup(easyRestGroup);
			easyRestModel.setFormat(format);
			easyRestModel.setMethod(method);
			easyRestModel.setName(name);
			easyRestModel.setPath(path);
			easyRestModel.setScript(script);
			easyRestModel.setSecret(secret);
			easyRestModel.setSpringBean(springBean);
			easyRestModel.setSsl(ssl);
			easyRestModel.setSwaggerDescription(swaggerDescription);
			easyRestModel.setSwaggerParameters(swaggerParameters);
			easyRestModel.setSwaggerRequestBody(swaggerRequestBody);
			easyRestModel.setSwaggerResponses(swaggerResponses);
			easyRestModel.setSwaggerSummary(swaggerSummary);

			return easyRestModel;
		}
	}
}
