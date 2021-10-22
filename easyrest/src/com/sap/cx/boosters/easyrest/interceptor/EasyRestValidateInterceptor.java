package com.sap.cx.boosters.easyrest.interceptor;

import javax.annotation.Resource;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;

import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.ValidateInterceptor;

public class EasyRestValidateInterceptor implements ValidateInterceptor<EasyRestModel> {

	@Resource
	private EasyRestService easyRestService;
	
	@Override
	public void onValidate(EasyRestModel easyRestModel, InterceptorContext ctx) throws InterceptorException {
		System.out.println("easyRestModel: " + easyRestModel);
		
	
		if (!easyRestService.isValidJSON(easyRestModel.getSwaggerParameters()))
		{
			InterceptorException ie = new InterceptorException("Swagger Parameters is not a valid JSON format");
			throw ie;
		}
		if (!easyRestService.isValidJSON(easyRestModel.getSwaggerRequestSchema()))
		{
			InterceptorException ie = new InterceptorException("Swagger Request schema is not a valid JSON format");
			throw ie;
		}
		if (!easyRestService.isValidJSON(easyRestModel.getSwaggerResponses()))
		{
			InterceptorException ie = new InterceptorException("Swagger Responses is not a valid JSON format");
			throw ie;
		}
	}

}
