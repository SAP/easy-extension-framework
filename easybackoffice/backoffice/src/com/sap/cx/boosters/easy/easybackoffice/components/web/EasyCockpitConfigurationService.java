/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.backoffice.config.impl.BackofficeCockpitConfigurationService;

/**
 * Adds the configurations of easy extensions again when the configuration is reset. A reset only knows those of the Backoffice and of the extensions that are
 * part of the build. It can come from the Application Orchestrator, from a login or a start with <code>backoffice.cockpitng.reset.triggers</code>, or from an
 * update of the system.
 */
public class EasyCockpitConfigurationService extends BackofficeCockpitConfigurationService {

    private final ThreadLocal<Boolean> resetting = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private volatile Runnable afterReset;

    @Override
    protected void resetToDefaultsInternal() {
        // The service can call this again while it is resetting, and does nothing then
        if (afterReset == null || resetting.get()) {
            super.resetToDefaultsInternal();
            return;
        }
        resetting.set(Boolean.TRUE);
        try {
            // Stored only once, at the end. So nobody sees a configuration without the easy extensions.
            this.withDelayedWrite(() -> {
                super.resetToDefaultsInternal();
                afterReset.run();
            });
        } finally {
            resetting.remove();
        }
    }

    /**
     * @param afterReset adds the configurations of the easy extensions. It must not throw an exception, or the reset would be lost.
     */
    public void setAfterReset(final Runnable afterReset) {
        this.afterReset = afterReset;
    }

}
