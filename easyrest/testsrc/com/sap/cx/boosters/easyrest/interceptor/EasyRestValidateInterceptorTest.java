package com.sap.cx.boosters.easyrest.interceptor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import javax.annotation.Resource;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;

import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.impex.jalo.ImpExException;
import de.hybris.platform.regioncache.region.CacheRegionProvider;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.exceptions.ModelSavingException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;

@IntegrationTest
public class EasyRestValidateInterceptorTest extends ServicelayerTransactionalTest {
	
	@Resource
	private ModelService modelService;
	
	@Resource
	private CacheRegionProvider cacheRegionProvider;
	
	@Resource
	private FlexibleSearchService flexibleSearchService;

	@Before
	public void setUp() throws ImpExException {
		importCsv("/test/integration/EasyRestValidateInterceptorTest.csv", null);
		cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").get(0).clearCache();
	}
	
	@After
	public void tearDown() {
		cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").get(0).clearCache();
	}

	@Test
	public void testParameterizedNonDuplicatePath() {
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
		assertEquals(2, count);
	}
	
	@Test
	public void testParameterizedDuplicatePath() {
		// given
		final EasyRestModel rest = modelService.create(EasyRestModel.class);
		rest.setName("InterceptorTestDuplicate");
		rest.setPath("/service1/{differentName}/test");
		rest.setMethod(HTTPMethods.GET);

		// when
		boolean saveFailedByInterceptor = false;
		try {
			modelService.save(rest);	
		} catch(final ModelSavingException exception) {
			if(exception.getMessage().contains("Path and HTTPMethod is already in use")) {
				saveFailedByInterceptor = true;
			}
		}
		
		// then
		assertTrue("EasyRestValidateInterceptor failed", saveFailedByInterceptor);
	}
	
	@Test
	public void testModification() {
		// given
		final EasyRestModel easyRestModel = flexibleSearchService.<EasyRestModel>search("SELECT {pk} FROM {EasyRest} WHERE {name} = 'InterceptorTest1'").getResult().get(0);
		easyRestModel.setCacheTTL(10);
		
		// when
		modelService.save(easyRestModel);
		
		// then
		final int count = flexibleSearchService.search("SELECT {pk} FROM {EasyRest} WHERE {name} = 'InterceptorTest1' AND {cacheTTL} = 10").getCount();
		assertEquals(1, count);
	}
}
