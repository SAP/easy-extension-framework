/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.repository.service.impl;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helper.EasyHelper;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.exceptions.ModelSavingException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
class DefaultEasyRepositoryServiceUnitTest {

    static Stream<Exception> failures() {
        return Stream.of(new EasyCoreException("manifest"), new ModelSavingException("interceptor"), new IllegalStateException("other"));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void eachFailureEndsTheTask(final Exception failure) throws EasyCoreException {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getItemtype()).thenReturn("type");
        final EasyLocalEventModel event = mock(EasyLocalEventModel.class);
        final EasyLogger easyLogger = mock(EasyLogger.class);
        final EasyHelper easyHelper = mock(EasyHelper.class);
        when(easyHelper.parseEasyExtensions(repository)).thenThrow(failure);
        @SuppressWarnings("unchecked")
        final EasyRepositoryProvider<EasyRepositoryModel> provider = mock(EasyRepositoryProvider.class);
        final DefaultEasyRepositoryService service = new DefaultEasyRepositoryService();
        service.setEasyLogger(easyLogger);
        service.setEasyHelper(easyHelper);
        service.setRepositoryProviders(Map.of("type", provider));

        assertSame(failure, assertThrows(Exception.class, () -> service.updateRepository(repository, event, true)));

        verify(easyLogger).logError(event, EasyExtensionTaskType.UPDATEREPOSITORY, failure);
        verify(easyLogger, never()).logEnd(any(), any());
    }
}
