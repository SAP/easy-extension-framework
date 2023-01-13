package com.sap.cx.boosters.easy.core.cng.exception.handler;

import com.hybris.cockpitng.dataaccess.facades.object.exceptions.ObjectDeletionException;
import com.hybris.cockpitng.service.ExceptionTranslationHandler;
import com.sap.cx.boosters.easy.core.interceptors.EasyRepositoryRemoveInterceptor;
import de.hybris.platform.servicelayer.exceptions.ModelRemovalException;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import org.apache.commons.lang3.StringUtils;
import org.zkoss.util.resource.Labels;

public class EasyRepositoryRemovalExceptionTranslationHandler implements ExceptionTranslationHandler {

    @Override
    public boolean canHandle(Throwable exception) {
        return exception instanceof ObjectDeletionException
                && exception.getCause() instanceof ModelRemovalException
                && exception.getCause().getCause() instanceof InterceptorException
                && ((InterceptorException) exception.getCause().getCause()).getInterceptor() instanceof EasyRepositoryRemoveInterceptor;
    }

    @Override
    public String toString(Throwable exception) {
        String messageCode = StringUtils.substringAfter(exception.getCause().getCause().getMessage(), "]:");
        return Labels.getLabel(messageCode);
    }


}
