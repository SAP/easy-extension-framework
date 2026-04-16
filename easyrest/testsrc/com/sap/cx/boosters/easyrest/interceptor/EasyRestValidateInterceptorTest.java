package com.sap.cx.boosters.easyrest.interceptor;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.impex.jalo.ImpExException;
import de.hybris.platform.regioncache.region.CacheRegionProvider;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.exceptions.ModelSavingException;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Stream;

@IntegrationTest
@Transactional
class EasyRestValidateInterceptorTest extends ServicelayerJUnit5BaseTest {

	@Resource
	private ModelService modelService;

	@Resource
	private CacheRegionProvider cacheRegionProvider;

	@Resource
	private FlexibleSearchService flexibleSearchService;

	@Resource
	private ImportService importService;

	/** Counter used to generate unique names / paths for each parameterized test invocation. */
	private static final AtomicInteger COUNTER = new AtomicInteger();

	@BeforeEach
	public void setUp() throws ImpExException {
		importService.importData(new ClasspathImpExResource("/test/integration/EasyRestValidateInterceptorTest.csv", "utf-8"));
		cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").getFirst().clearCache();
	}

	@AfterEach
	public void tearDown() {
		cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").getFirst().clearCache();
	}

	// -------------------------------------------------------------------------
	// Non-parameterized tests
	// -------------------------------------------------------------------------

	@Test
	void testParameterizedNonDuplicatePath() {
		// given
		final EasyRestModel rest = modelService.create(EasyRestModel.class);
		rest.setName("InterceptorTestNonDuplicate");
		rest.setPath("/service1/{path1}");
		rest.setMethod(HTTPMethods.GET);

		final EasyRestModel rest2 = modelService.create(EasyRestModel.class);
		rest2.setName("InterceptorTestNonDuplicate2");
		rest2.setPath("/service1/{path1}/test");
		rest2.setMethod(HTTPMethods.POST);

		// when
		modelService.saveAll(rest, rest2);

		// then
		final int count = flexibleSearchService.search("SELECT {pk} FROM {EasyRest} WHERE {name} in ('InterceptorTestNonDuplicate', 'InterceptorTestNonDuplicate2')").getCount();
		Assertions.assertEquals(2, count);
	}

	@Test
	void testModification() {
		// given
		final EasyRestModel easyRestModel = flexibleSearchService.<EasyRestModel>search("SELECT {pk} FROM {EasyRest} WHERE {name} = 'InterceptorTest1'").getResult().getFirst();
		easyRestModel.setCacheTTL(10);

		// when
		modelService.save(easyRestModel);

		// then
		final int count = flexibleSearchService.search("SELECT {pk} FROM {EasyRest} WHERE {name} = 'InterceptorTest1' AND {cacheTTL} = 10").getCount();
		Assertions.assertEquals(1, count);
	}

	@Test
	void testSamePathDifferentMethodIsAllowed() {
		// given – same parameterized path as InterceptorTest1 but a different HTTP method
		final EasyRestModel rest = modelService.create(EasyRestModel.class);
		rest.setName("InterceptorTestDifferentMethod");
		rest.setPath("/service1/{differentName}/test");
		rest.setMethod(HTTPMethods.POST);

		// when
		modelService.save(rest);

		// then
		final int count = flexibleSearchService.search("SELECT {pk} FROM {EasyRest} WHERE {name} = 'InterceptorTestDifferentMethod'").getCount();
		Assertions.assertEquals(1, count);
	}

	@Test
	void testValidSwaggerFieldsJson() {
		// given
		final EasyRestModel rest = modelService.create(EasyRestModel.class);
		rest.setName("InterceptorTestValidSwagger");
		rest.setPath("/service2/swaggervalid");
		rest.setMethod(HTTPMethods.GET);
		rest.setSwaggerParameters("[{\"name\": \"id\"}]");
		rest.setSwaggerRequestBody("{\"type\": \"object\"}");
		rest.setSwaggerResponses("{\"200\": {\"description\": \"OK\"}}");

		// when
		modelService.save(rest);

		// then
		final int count = flexibleSearchService.search("SELECT {pk} FROM {EasyRest} WHERE {name} = 'InterceptorTestValidSwagger'").getCount();
		Assertions.assertEquals(1, count);
	}

	@Test
	void testAuthenticationNoneWithoutSslSucceeds() {
		// given – NONE is exempt from the SSL requirement
		final EasyRestModel rest = modelService.create(EasyRestModel.class);
		rest.setName("InterceptorTestAuthNoneNoSsl");
		rest.setPath("/service3/authnonenossl");
		rest.setMethod(HTTPMethods.GET);
		rest.setSsl(false);
		rest.setAuthenticationMethod(AuthenticationMethod.NONE);

		// when
		modelService.save(rest);

		// then
		final int count = flexibleSearchService.search("SELECT {pk} FROM {EasyRest} WHERE {name} = 'InterceptorTestAuthNoneNoSsl'").getCount();
		Assertions.assertEquals(1, count);
	}

	// -------------------------------------------------------------------------
	// Parameterized: duplicate-path detection
	// Both paths are parameterized equivalents of /service1/{path1}/test (GET)
	// which already exists as InterceptorTest1 in the seed data.
	// -------------------------------------------------------------------------

	static Stream<Arguments> duplicatePaths() {
		return Stream.of(
				Arguments.of("InterceptorTestDuplicate",  "/service1/{differentName}/test", HTTPMethods.GET),
				Arguments.of("InterceptorTestDupOnSave",  "/service1/{anyParam}/test",      HTTPMethods.GET)
		);
	}

	@ParameterizedTest(name = "[{index}] name={0}, path={1}, method={2}")
	@MethodSource("duplicatePaths")
	void testDuplicatePathAndMethodFails(final String name, final String path, final HTTPMethods method) {
		// given
		final EasyRestModel rest = modelService.create(EasyRestModel.class);
		rest.setName(name);
		rest.setPath(path);
		rest.setMethod(method);

		// when
		boolean saveFailedByInterceptor = false;
		try {
			modelService.save(rest);
		} catch (final ModelSavingException exception) {
			if (exception.getMessage().contains("Path and HTTPMethod is already in use")) {
				saveFailedByInterceptor = true;
			}
		}

		// then
		Assertions.assertTrue(saveFailedByInterceptor,
				"EasyRestValidateInterceptor should reject duplicate parameterized path and method");
	}

	// -------------------------------------------------------------------------
	// Parameterized: invalid swagger JSON fields
	// Each case applies an invalid JSON value to one swagger field and expects
	// the matching error message in the ModelSavingException.
	// -------------------------------------------------------------------------

	static Stream<Arguments> invalidSwaggerJsonCases() {
		return Stream.of(
				Arguments.of(
						"Params",
						(Consumer<EasyRestModel>) m -> m.setSwaggerParameters("not-valid-json"),
						"Swagger Parameters is not a valid JSON format"
				),
				Arguments.of(
						"RequestBody",
						(Consumer<EasyRestModel>) m -> m.setSwaggerRequestBody("{invalid json}"),
						"Swagger Request body is not a valid JSON format"
				),
				Arguments.of(
						"Responses",
						(Consumer<EasyRestModel>) m -> m.setSwaggerResponses("<not-json>"),
						"Swagger Responses is not a valid JSON format"
				)
		);
	}

	@ParameterizedTest(name = "[{index}] swagger field={0}")
	@MethodSource("invalidSwaggerJsonCases")
	void testInvalidSwaggerJsonFails(final String fieldLabel,
			final Consumer<EasyRestModel> swaggerSetter,
			final String expectedMessage) {
		// given
		final int id = COUNTER.incrementAndGet();
		final EasyRestModel rest = modelService.create(EasyRestModel.class);
		rest.setName("InterceptorTestInvalidSwagger_" + fieldLabel + "_" + id);
		rest.setPath("/service2/swagger/" + fieldLabel.toLowerCase() + "/" + id);
		rest.setMethod(HTTPMethods.GET);
		swaggerSetter.accept(rest);

		// when
		boolean saveFailedByInterceptor = false;
		try {
			modelService.save(rest);
		} catch (final ModelSavingException exception) {
			if (exception.getMessage().contains(expectedMessage)) {
				saveFailedByInterceptor = true;
			}
		}

		// then
		Assertions.assertTrue(saveFailedByInterceptor,
				"EasyRestValidateInterceptor should reject invalid " + fieldLabel + " JSON");
	}

	// -------------------------------------------------------------------------
	// Parameterized: every non-NONE AuthenticationMethod fails without SSL
	// -------------------------------------------------------------------------

	@ParameterizedTest(name = "[{index}] authMethod={0} requires SSL")
	@EnumSource(value = AuthenticationMethod.class, names = "NONE", mode = EnumSource.Mode.EXCLUDE)
	void testNonNoneAuthenticationWithoutSslFails(final AuthenticationMethod authMethod) {
		// given
		final int id = COUNTER.incrementAndGet();
		final EasyRestModel rest = modelService.create(EasyRestModel.class);
		rest.setName("InterceptorTestAuth_" + authMethod.name() + "_" + id);
		rest.setPath("/service3/auth/" + authMethod.name().toLowerCase() + "/" + id);
		rest.setMethod(HTTPMethods.GET);
		rest.setSsl(false);
		rest.setAuthenticationMethod(authMethod);

		// when
		boolean saveFailedByInterceptor = false;
		try {
			modelService.save(rest);
		} catch (final ModelSavingException exception) {
			if (exception.getMessage().contains("Authentication is not supported without SSL.")) {
				saveFailedByInterceptor = true;
			}
		}

		// then
		Assertions.assertTrue(saveFailedByInterceptor,
				"EasyRestValidateInterceptor should reject " + authMethod + " authentication without SSL");
	}

	// -------------------------------------------------------------------------
	// Parameterized: SSL-gated validation – both "auth without SSL" and
	// "webhook secret without SSL" follow the same save-fails / save-succeeds
	// pattern, parameterized over the model configuration and expected message.
	// -------------------------------------------------------------------------

	static Stream<Arguments> sslGatedValidationCases() {
		return Stream.of(
				Arguments.of(
						"AuthNoSsl",
						"Authentication is not supported without SSL.",
						(Consumer<EasyRestModel>) m -> {
							m.setSsl(false);
							m.setAuthenticationMethod(AuthenticationMethod.BASIC_AUTH);
						}
				),
				Arguments.of(
						"SecretNoSsl",
						"Webhook secret is not supported without SSL.",
						(Consumer<EasyRestModel>) m -> {
							m.setSsl(false);
							m.setSecret("myWebhookSecret");
						}
				),
				Arguments.of(
						"AuthWithSsl",
						null, // null means we expect success
						(Consumer<EasyRestModel>) m -> {
							m.setSsl(true);
							m.setAuthenticationMethod(AuthenticationMethod.BASIC_AUTH);
						}
				),
				Arguments.of(
						"SecretWithSsl",
						null,
						(Consumer<EasyRestModel>) m -> {
							m.setSsl(true);
							m.setSecret("myWebhookSecret");
						}
				)
		);
	}

	@ParameterizedTest(name = "[{index}] case={0}")
	@MethodSource("sslGatedValidationCases")
	void testSslGatedValidation(final String caseLabel,
			final String expectedErrorFragment,
			final Consumer<EasyRestModel> modelConfigurator) {
		// given
		final int id = COUNTER.incrementAndGet();
		final EasyRestModel rest = modelService.create(EasyRestModel.class);
		rest.setName("InterceptorTestSslGated_" + caseLabel + "_" + id);
		rest.setPath("/service3/ssl/" + caseLabel.toLowerCase() + "/" + id);
		rest.setMethod(HTTPMethods.POST);
		modelConfigurator.accept(rest);

		if (expectedErrorFragment == null) {
			// when + then (success path)
			modelService.save(rest);
			final int count = flexibleSearchService
					.search("SELECT {pk} FROM {EasyRest} WHERE {name} = 'InterceptorTestSslGated_" + caseLabel + "_" + id + "'")
					.getCount();
			Assertions.assertEquals(1, count);
		} else {
			// when
			boolean saveFailedByInterceptor = false;
			try {
				modelService.save(rest);
			} catch (final ModelSavingException exception) {
				if (exception.getMessage().contains(expectedErrorFragment)) {
					saveFailedByInterceptor = true;
				}
			}
			// then
			Assertions.assertTrue(saveFailedByInterceptor,
					"EasyRestValidateInterceptor should have rejected the save for case: " + caseLabel);
		}
	}
}
