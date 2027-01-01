/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.jalo.JaloConnection;
import de.hybris.platform.search.restriction.SearchRestrictionService;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.session.SessionExecutionBody;
import de.hybris.platform.servicelayer.session.SessionService;
import de.hybris.platform.servicelayer.tenant.TenantService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;

import java.util.List;

/**
 * Registers placeholders for the handlers of dynamic attributes whose easy extensions are not loaded.
 * <p>
 * The attributes are in the database, but their handlers are beans of easy extensions. These are only loaded in a server, and
 * only after its start. SAP Commerce can't use a type at all if one of its handlers is missing, so <code>ant updatesystem</code>
 * would fail if an extension has a dynamic attribute for carts.
 */
public class EasyMissingAttributeHandlers implements TenantListener, BeanFactoryAware, InitializingBean, DisposableBean {

    private static final Logger LOG = LoggerFactory.getLogger(EasyMissingAttributeHandlers.class);

    private static final String HANDLERS = "SELECT DISTINCT {attributeHandler} FROM {AttributeDescriptor} WHERE {extensionName} = ?extension AND {attributeHandler} IS NOT NULL";

    private FlexibleSearchService flexibleSearchService;

    private SearchRestrictionService searchRestrictionService;

    private SessionService sessionService;

    private TenantService tenantService;

    private ConfigurableListableBeanFactory beanFactory;

    private String tenantId;

    @Override
    public void afterPropertiesSet() {
        tenantId = tenantService.getCurrentTenantId();
        Registry.registerTenantListener(this);
    }

    @Override
    public void destroy() {
        Registry.unregisterTenantListener(this);
    }

    /**
     * Also runs in a system update, which starts the tenant again after it has updated the types. Nothing may be thrown from here.
     */
    @Override
    public void afterTenantStartUp(final Tenant tenant) {
        if (!tenant.getTenantID().equals(tenantId)) {
            return;
        }
        try {
            if (isSystemInitialized()) {
                this.registerPlaceholders();
            }
        } catch (final RuntimeException exception) {
            LOG.warn("Can't check if the handlers of the dynamic attributes exist. Types with such an attribute can't be used until their easy extension is loaded.", exception);
        }
    }

    boolean isSystemInitialized() {
        return JaloConnection.getInstance().isSystemInitialized();
    }

    private void registerPlaceholders() {
        final List<String> missing = this.findHandlers().stream().filter(handler -> !handler.isBlank() && !beanFactory.containsBean(handler)).toList();
        // The definition of the extension replaces a bean without one
        missing.forEach(handler -> beanFactory.registerSingleton(handler, new EasyAttributeHandlerPlaceholder(beanFactory, handler)));
        if (!missing.isEmpty()) {
            LOG.info("These handlers of dynamic attributes have placeholders until their easy extensions are loaded: {}", missing);
        }
    }

    private List<String> findHandlers() {
        return sessionService.executeInLocalView(new SessionExecutionBody() {
            @Override
            public Object execute() {
                searchRestrictionService.disableSearchRestrictions();
                final FlexibleSearchQuery query = new FlexibleSearchQuery(HANDLERS);
                query.addQueryParameter("extension", EasytypeConstants.EXTENSIONNAME);
                query.setResultClassList(List.of(String.class));
                query.setDisableCaching(true);
                return flexibleSearchService.<String>search(query).getResult();
            }
        });
    }

    @Override
    public void beforeTenantShutDown(final Tenant tenant) {
        // Nothing to do, the placeholders stay until the beans of the extensions replace them
    }

    @Override
    public void afterSetActivateSession(final Tenant tenant) {
        // Nothing to do
    }

    @Override
    public void beforeUnsetActivateSession(final Tenant tenant) {
        // Nothing to do
    }

    @Override
    public void setBeanFactory(final BeanFactory beanFactory) {
        this.beanFactory = (ConfigurableListableBeanFactory) beanFactory;
    }

    public void setFlexibleSearchService(final FlexibleSearchService flexibleSearchService) {
        this.flexibleSearchService = flexibleSearchService;
    }

    public void setSearchRestrictionService(final SearchRestrictionService searchRestrictionService) {
        this.searchRestrictionService = searchRestrictionService;
    }

    public void setSessionService(final SessionService sessionService) {
        this.sessionService = sessionService;
    }

    public void setTenantService(final TenantService tenantService) {
        this.tenantService = tenantService;
    }
}
