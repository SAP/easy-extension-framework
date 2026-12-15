package com.sap.cx.boosters.easyrest.interceptor;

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

}
