/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.cockpitng.core.ui.WidgetInstance;
import com.hybris.cockpitng.engine.impl.DefaultSessionWidgetInstanceRegistry;
import org.zkoss.zk.ui.Execution;
import org.zkoss.zk.ui.Executions;
import org.zkoss.zk.ui.Session;

import java.util.Map;

/**
 * Each user keeps their widget tree for the whole session. This gives them the new one when they load the page after a change of the components, so they do
 * not have to log in again.
 */
public class EasySessionWidgetInstanceRegistry extends DefaultSessionWidgetInstanceRegistry {

    static final String GENERATION = "easyBackofficeComponentsGeneration";

    private EasyBackofficeComponents easyBackofficeComponents;

    @Override
    protected Map<String, WidgetInstance> getWidgetInstanceMap() {
        final Map<String, WidgetInstance> instances = super.getWidgetInstanceMap();
        final Execution execution = this.getExecution();
        // Only when the page is loaded. An open page goes on with its own widgets.
        if (execution != null && !execution.isAsyncUpdate(null)) {
            final Session session = execution.getSession();
            final Long current = easyBackofficeComponents.getGeneration();
            final Object seen = session.getAttribute(GENERATION);
            if (!current.equals(seen)) {
                if (seen != null) {
                    instances.clear();
                }
                session.setAttribute(GENERATION, current);
            }
        }
        return instances;
    }

    protected Execution getExecution() {
        return Executions.getCurrent();
    }

    public void setEasyBackofficeComponents(final EasyBackofficeComponents easyBackofficeComponents) {
        this.easyBackofficeComponents = easyBackofficeComponents;
    }

}
