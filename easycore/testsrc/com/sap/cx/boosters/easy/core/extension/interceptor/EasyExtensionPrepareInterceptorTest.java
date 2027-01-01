/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.interceptor;

import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@UnitTest
class EasyExtensionPrepareInterceptorTest {

    @InjectMocks
    private EasyExtensionPrepareInterceptor interceptor;

    @Mock
    private InterceptorContext ctx;

    @BeforeEach
    void setUp() throws Exception {
        interceptor = new EasyExtensionPrepareInterceptor();
        MockitoAnnotations.openMocks(this).close();
    }

    // ── uninstall path: INSTALLED flag flipped to false ───────────────────

    @Test
    void onPrepare_existingExtensionMarkedNotInstalled_clearsInstalledVersionData() {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(ctx.isNew(extension)).thenReturn(false);
        when(ctx.isModified(extension, EasyExtensionModel.INSTALLED)).thenReturn(true);
        when(extension.getInstalled()).thenReturn(false);

        Map<ExtensionVersionType, String> version = new EnumMap<>(ExtensionVersionType.class);
        version.put(ExtensionVersionType.AVAILABLE, "1.0");
        version.put(ExtensionVersionType.INSTALLED, "1.0");
        when(extension.getVersion()).thenReturn(version);

        Map<ExtensionVersionType, String> revision = new EnumMap<>(ExtensionVersionType.class);
        revision.put(ExtensionVersionType.INSTALLED, "abc");
        when(extension.getRevision()).thenReturn(revision);

        Map<ExtensionVersionType, String> easyVersion = new EnumMap<>(ExtensionVersionType.class);
        easyVersion.put(ExtensionVersionType.INSTALLED, "0.5");
        when(extension.getEasyVersion()).thenReturn(easyVersion);

        Map<ExtensionVersionType, String> release = new EnumMap<>(ExtensionVersionType.class);
        release.put(ExtensionVersionType.AVAILABLE, "v2");
        release.put(ExtensionVersionType.INSTALLED, "v1");
        when(extension.getRelease()).thenReturn(release);

        interceptor.onPrepare(extension, ctx);

        assertEquals(Map.of(ExtensionVersionType.AVAILABLE, "v2"), release);
        verify(extension).setCurrentPhase(null);
        verify(extension).setPriority(-1);
    }

    @Test
    void onPrepare_newExtension_doesNotClearVersionData() {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(ctx.isNew(extension)).thenReturn(true);
        when(ctx.isModified(extension, EasyExtensionModel.REVISION)).thenReturn(false);

        interceptor.onPrepare(extension, ctx);

        verify(extension, never()).setCurrentPhase(any());
        verify(extension, never()).setPriority(anyInt());
        verify(extension, never()).setInstalled(any());
    }

    // ── install path: only EasyExtensionVersionUpdateTaskProcessor marks an extension as installed ──

    @Test
    void onPrepare_revisionModifiedWithInstalledKey_doesNotSetInstalled() {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(ctx.isNew(extension)).thenReturn(false);
        when(ctx.isModified(extension, EasyExtensionModel.INSTALLED)).thenReturn(false);
        when(ctx.isModified(extension, EasyExtensionModel.REVISION)).thenReturn(true);

        Map<ExtensionVersionType, String> revision = new EnumMap<>(ExtensionVersionType.class);
        revision.put(ExtensionVersionType.INSTALLED, "rev123");
        when(extension.getRevision()).thenReturn(revision);

        interceptor.onPrepare(extension, ctx);

        verify(extension, never()).setInstalled(any());
    }

    @Test
    void onPrepare_revisionModifiedWithoutInstalledKey_doesNotSetInstalled() {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(ctx.isNew(extension)).thenReturn(false);
        when(ctx.isModified(extension, EasyExtensionModel.INSTALLED)).thenReturn(false);
        when(ctx.isModified(extension, EasyExtensionModel.REVISION)).thenReturn(true);
        when(extension.getRevision()).thenReturn(Map.of(ExtensionVersionType.AVAILABLE, "xyz"));

        interceptor.onPrepare(extension, ctx);

        verify(extension, never()).setInstalled(any());
    }

    @Test
    void onPrepare_revisionNotModified_doesNotSetInstalled() {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(ctx.isNew(extension)).thenReturn(false);
        when(ctx.isModified(extension, EasyExtensionModel.INSTALLED)).thenReturn(false);
        when(ctx.isModified(extension, EasyExtensionModel.REVISION)).thenReturn(false);

        interceptor.onPrepare(extension, ctx);

        verify(extension, never()).setInstalled(any());
    }

    // ── lastInstalledRevision backfill ────────────────────────────────────

    @ParameterizedTest(name = "uninstall with existing installed revision [{0}] saves last revision")
    @ValueSource(strings = {"rev001", "abc1234567", "main@1.0.0"})
    void onPrepare_uninstall_withInstalledRevision_savesLastInstalledRevision(String installedRev) {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(ctx.isNew(extension)).thenReturn(false);
        when(ctx.isModified(extension, EasyExtensionModel.INSTALLED)).thenReturn(true);
        when(extension.getInstalled()).thenReturn(false);

        Map<ExtensionVersionType, String> revision = new EnumMap<>(ExtensionVersionType.class);
        revision.put(ExtensionVersionType.INSTALLED, installedRev);
        when(extension.getRevision()).thenReturn(revision);

        Map<ExtensionVersionType, String> version = new EnumMap<>(ExtensionVersionType.class);
        version.put(ExtensionVersionType.AVAILABLE, "1.0");
        version.put(ExtensionVersionType.INSTALLED, "1.0");
        when(extension.getVersion()).thenReturn(version);

        Map<ExtensionVersionType, String> easyVersion = new EnumMap<>(ExtensionVersionType.class);
        easyVersion.put(ExtensionVersionType.INSTALLED, "0.5");
        when(extension.getEasyVersion()).thenReturn(easyVersion);

        interceptor.onPrepare(extension, ctx);

        verify(extension).setLastInstalledRevision(installedRev);
    }
}
