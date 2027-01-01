/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.model.user.TitleModel;
import de.hybris.platform.search.restriction.SearchRestrictionService;
import de.hybris.platform.servicelayer.exceptions.SystemException;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import de.hybris.platform.servicelayer.model.attribute.DynamicLocalizedAttributeHandler;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.search.impl.SearchResultImpl;
import de.hybris.platform.servicelayer.session.SessionExecutionBody;
import de.hybris.platform.servicelayer.session.SessionService;
import de.hybris.platform.servicelayer.tenant.TenantService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
class EasyMissingAttributeHandlersTest {

    private static final String HANDLER = "easySummaryHandler";

    private final FlexibleSearchService flexibleSearchService = mock(FlexibleSearchService.class);
    private final SessionService sessionService = mock(SessionService.class);
    private final Tenant tenant = mock(Tenant.class);
    private final DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
    private final TitleModel title = new TitleModel();
    private boolean initialized = true;

    private final EasyMissingAttributeHandlers handlers = new EasyMissingAttributeHandlers() {
        @Override
        boolean isSystemInitialized() {
            return initialized;
        }
    };

    @BeforeEach
    void setUp() {
        final TenantService tenantService = mock(TenantService.class);
        when(tenantService.getCurrentTenantId()).thenReturn("master");
        when(tenant.getTenantID()).thenReturn("master");
        when(sessionService.executeInLocalView(any())).thenAnswer(call -> call.<SessionExecutionBody>getArgument(0).execute());
        find(HANDLER);
        handlers.setTenantService(tenantService);
        handlers.setSessionService(sessionService);
        handlers.setFlexibleSearchService(flexibleSearchService);
        handlers.setSearchRestrictionService(mock(SearchRestrictionService.class));
        handlers.setBeanFactory(beanFactory);
        handlers.afterPropertiesSet();
    }

    @AfterEach
    void tearDown() {
        handlers.destroy();
    }

    @Test
    void aMissingHandlerHasAPlaceholderThatNamesIt() {
        handlers.afterTenantStartUp(tenant);

        final DynamicLocalizedAttributeHandler<Object, TitleModel> placeholder = placeholder();
        assertTrue(assertThrows(SystemException.class, () -> placeholder.get(title)).getMessage().contains(HANDLER));
        assertThrows(SystemException.class, () -> placeholder.set(title, "text"));
        assertThrows(SystemException.class, () -> placeholder.get(title, Locale.GERMAN));
        assertThrows(SystemException.class, () -> placeholder.set(title, "text", Locale.GERMAN));
    }

    @Test
    void theBeanOfTheExtensionReplacesThePlaceholderAndGetsItsCalls() {
        handlers.afterTenantStartUp(tenant);
        final DynamicLocalizedAttributeHandler<Object, TitleModel> placeholder = placeholder();

        beanFactory.registerBeanDefinition(HANDLER, BeanDefinitionBuilder.genericBeanDefinition(SummaryHandler.class).getBeanDefinition());

        final SummaryHandler handler = beanFactory.getBean(HANDLER, SummaryHandler.class);
        placeholder.set(title, "text");
        assertEquals("text", handler.value);
        assertEquals("text", placeholder.get(title));
        // It knows no languages
        placeholder.set(title, "other", Locale.GERMAN);
        assertEquals("other", placeholder.get(title, Locale.GERMAN));
    }

    @Test
    void theAliasOfAnExtensionReplacesThePlaceholderToo() {
        handlers.afterTenantStartUp(tenant);
        final DynamicLocalizedAttributeHandler<Object, TitleModel> placeholder = placeholder();

        beanFactory.registerBeanDefinition("defaultSummaryHandler", BeanDefinitionBuilder.genericBeanDefinition(SummaryHandler.class).getBeanDefinition());
        beanFactory.registerAlias("defaultSummaryHandler", HANDLER);
        placeholder.set(title, "text");

        assertEquals("text", beanFactory.getBean(HANDLER, SummaryHandler.class).value);
    }

    @Test
    void aLocalizedHandlerGetsTheLanguage() {
        handlers.afterTenantStartUp(tenant);
        final DynamicLocalizedAttributeHandler<Object, TitleModel> placeholder = placeholder();
        @SuppressWarnings("unchecked") final DynamicLocalizedAttributeHandler<Object, TitleModel> localized = mock(DynamicLocalizedAttributeHandler.class);
        when(localized.get(title, Locale.GERMAN)).thenReturn("berechnet");
        beanFactory.destroySingleton(HANDLER);
        beanFactory.registerSingleton(HANDLER, localized);

        assertEquals("berechnet", placeholder.get(title, Locale.GERMAN));
        placeholder.set(title, "deutsch", Locale.GERMAN);

        verify(localized).set(title, "deutsch", Locale.GERMAN);
    }

    @Test
    void anExistingHandlerStays() {
        final SummaryHandler handler = new SummaryHandler();
        beanFactory.registerSingleton(HANDLER, handler);

        handlers.afterTenantStartUp(tenant);

        assertSame(handler, beanFactory.getBean(HANDLER));
    }

    /** A system update starts the tenant again. */
    @Test
    void aSecondStartKeepsThePlaceholderAndFindsNewHandlers() {
        handlers.afterTenantStartUp(tenant);
        final Object placeholder = beanFactory.getBean(HANDLER);
        find(HANDLER, "easyOtherHandler");

        handlers.afterTenantStartUp(tenant);

        assertSame(placeholder, beanFactory.getBean(HANDLER));
        assertTrue(beanFactory.containsBean("easyOtherHandler"));
    }

    @Test
    void nothingIsSearchedForAnotherTenantOrWithoutATypeSystem() {
        final Tenant other = mock(Tenant.class);
        when(other.getTenantID()).thenReturn("junit");

        handlers.afterTenantStartUp(other);
        initialized = false;
        handlers.afterTenantStartUp(tenant);

        verify(flexibleSearchService, never()).search(any(FlexibleSearchQuery.class));
        assertFalse(beanFactory.containsBean(HANDLER));
    }

    @Test
    void aFailedSearchDoesNotStopTheStart() {
        when(flexibleSearchService.search(any(FlexibleSearchQuery.class))).thenThrow(new IllegalStateException("no table"));

        handlers.afterTenantStartUp(tenant);

        assertFalse(beanFactory.containsBean(HANDLER));
    }

    private void find(final String... names) {
        when(flexibleSearchService.<Object>search(any(FlexibleSearchQuery.class))).thenReturn(new SearchResultImpl<>(List.of(names), names.length, 0, 0));
    }

    @SuppressWarnings("unchecked")
    private DynamicLocalizedAttributeHandler<Object, TitleModel> placeholder() {
        return (DynamicLocalizedAttributeHandler<Object, TitleModel>) beanFactory.getBean(HANDLER);
    }

    static class SummaryHandler implements DynamicAttributeHandler<Object, TitleModel> {

        private Object value;

        @Override
        public Object get(final TitleModel model) {
            return value;
        }

        @Override
        public void set(final TitleModel model, final Object value) {
            this.value = value;
        }
    }
}
