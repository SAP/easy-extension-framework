/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.repository.handler;

import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@UnitTest
class EasyRepositoryChecksumHashAttributeHandlerTest {

    @InjectMocks
    private EasyRepositoryChecksumHashAttributeHandler handler;

    @Mock
    private EasyRepositoryService easyRepositoryService;

    @Mock
    private EasyRepositoryProvider<EasyRepositoryModel> provider;

    @BeforeEach
    void setUp() throws Exception {
        handler = new EasyRepositoryChecksumHashAttributeHandler();
        MockitoAnnotations.openMocks(this).close();
    }

    // ── get ───────────────────────────────────────────────────────────────

    @Test
    void get_validatedRepository_delegatesToProviderAndReturnsHash() {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        when(repo.getValidated()).thenReturn(true);
        when(repo.getItemtype()).thenReturn("EasyGitRepository");
        when(easyRepositoryService.getRepositoryProvider("EasyGitRepository")).thenReturn(provider);
        when(provider.calculateRepositoryHash(repo)).thenReturn("abc123hash");

        String result = handler.get(repo);

        assertEquals("abc123hash", result);
        verify(provider).calculateRepositoryHash(repo);
    }

    @ParameterizedTest(name = "validated={0} returns null without calling provider")
    @ValueSource(booleans = {false})
    void get_notValidated_returnsNull(boolean validated) {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        when(repo.getValidated()).thenReturn(validated);

        String result = handler.get(repo);

        assertNull(result);
        verifyNoInteractions(easyRepositoryService);
    }

    @Test
    void get_validatedFalse_returnsNull() {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        when(repo.getValidated()).thenReturn(false);

        assertNull(handler.get(repo));
        verifyNoInteractions(provider);
    }

    @Test
    void get_validatedNull_returnsNull() {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        when(repo.getValidated()).thenReturn(null);

        assertNull(handler.get(repo));
        verifyNoInteractions(provider);
    }

    // ── set ───────────────────────────────────────────────────────────────

    @Test
    void set_alwaysThrowsUnsupportedOperationException() {
        EasyRepositoryModel repo = mock(EasyRepositoryModel.class);

        assertThrows(UnsupportedOperationException.class, () -> handler.set(repo, "any-hash"));
    }
}

