/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.repository.interceptor;

import com.sap.cx.boosters.easy.core.helper.EasyHelper;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.mockito.Mockito.*;

@UnitTest
class EasyRepositoryPrepareInterceptorTest {

    @InjectMocks
    private EasyRepositoryPrepareInterceptor interceptor;

    @Mock private EasyHelper easyHelper;
    @Mock private InterceptorContext interceptorContext;

    @BeforeEach
    void setUp() throws Exception {
        interceptor = new EasyRepositoryPrepareInterceptor();
        MockitoAnnotations.openMocks(this).close();
        when(easyHelper.sanitize(anyString())).thenAnswer(inv -> inv.getArgument(0));
    }

    // ── location already set ──────────────────────────────────────────────

    @ParameterizedTest(name = "non-blank location [{0}] is preserved")
    @ValueSource(strings = {"/existing-location", "/some/nested/path", "already-set"})
    void onPrepare_locationAlreadySet_doesNotOverwrite(String existingLocation) {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        when(repo.getLocation()).thenReturn(existingLocation);

        interceptor.onPrepare(repo, interceptorContext);

        verify(repo, never()).setLocation(anyString());
    }

    // ── location blank or null ────────────────────────────────────────────

    @ParameterizedTest(name = "blank/null location [{0}] is derived from code")
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void onPrepare_locationBlankOrNull_setsLocationFromCode(String blankLocation) {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        when(repo.getLocation()).thenReturn(blankLocation);
        when(repo.getCode()).thenReturn("my-repo");

        interceptor.onPrepare(repo, interceptorContext);

        verify(repo).setLocation("/my-repo");
        verify(easyHelper).sanitize("my-repo");
    }

    @Test
    void onPrepare_locationBlank_sanitizesCodeBeforeSettingLocation() {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        when(repo.getLocation()).thenReturn("");
        when(repo.getCode()).thenReturn("my repo!@#");
        when(easyHelper.sanitize("my repo!@#")).thenReturn("myrepo");

        interceptor.onPrepare(repo, interceptorContext);

        verify(repo).setLocation("/myrepo");
    }
}
