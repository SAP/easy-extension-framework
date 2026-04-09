/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.widgets.actions;

import com.hybris.cockpitng.actions.ActionContext;
import com.hybris.cockpitng.actions.ActionResult;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

/**
 * Unit tests for {@link EasyBackofficeAction}.
 */
@UnitTest
public class EasyBackofficeActionTest {

    @InjectMocks
    private EasyBackofficeAction easyBackofficeAction;

    @Before
    public void setUp() throws Exception {
        openMocks(this).close();
    }

    @Test
    public void testPerformReturnsErrorWhenContextDataIsNull() {
        // given
        @SuppressWarnings("unchecked")
        ActionContext<Object> actionContext = mock(ActionContext.class);
        when(actionContext.getData()).thenReturn(null);

        // when
        ActionResult<Object> result = easyBackofficeAction.perform(actionContext);

        // then
        assertNotNull(result);
        assertEquals(ActionResult.ERROR, result.getResultCode());
    }

    @Test
    public void testPerformReturnSuccessWhenContextDataIsPresent() {
        // given
        @SuppressWarnings("unchecked")
        ActionContext<Object> actionContext = mock(ActionContext.class);
        final Object testData = new Object();
        when(actionContext.getData()).thenReturn(testData);
        when(actionContext.getParameters()).thenReturn(new HashMap<>());

        // Create a spy so we can capture sendOutput calls
        EasyBackofficeAction actionSpy = spy(easyBackofficeAction);
        doNothing().when(actionSpy).sendOutput(anyString(), any());

        // when
        ActionResult<Object> result = actionSpy.perform(actionContext);

        // then
        assertNotNull(result);
        assertEquals("success", result.getResultCode());
    }

    @Test
    public void testPerformSendsActionDataWithCurrentItem() {
        // given
        @SuppressWarnings("unchecked")
        ActionContext<Object> actionContext = mock(ActionContext.class);
        final Object testData = "testItem";
        final Map<String, Object> parameters = new HashMap<>();
        parameters.put("urlGenerator", "someBean");
        when(actionContext.getData()).thenReturn(testData);
        when(actionContext.getParameters()).thenReturn(parameters);

        EasyBackofficeAction actionSpy = spy(easyBackofficeAction);
        doNothing().when(actionSpy).sendOutput(anyString(), any());

        // when
        actionSpy.perform(actionContext);

        // then - verify that sendOutput was called with 'actionData' containing the current item
        verify(actionSpy).sendOutput(eq("actionData"), argThat(arg -> {
            @SuppressWarnings("unchecked")
            Map<String, Object> actionData = (Map<String, Object>) arg;
            return testData.equals(actionData.get("currentItem"))
                    && "someBean".equals(actionData.get("urlGenerator"));
        }));
    }

    @Test
    public void testPerformDoesNotOverrideCurrentItemIfAlreadyInParameters() {
        // given - parameters already contain currentItem
        @SuppressWarnings("unchecked")
        ActionContext<Object> actionContext = mock(ActionContext.class);
        final Object contextData = "contextItem";
        final Object explicitCurrentItem = "explicitItem";
        final Map<String, Object> parameters = new HashMap<>();
        parameters.put("currentItem", explicitCurrentItem);
        when(actionContext.getData()).thenReturn(contextData);
        when(actionContext.getParameters()).thenReturn(parameters);

        EasyBackofficeAction actionSpy = spy(easyBackofficeAction);
        doNothing().when(actionSpy).sendOutput(anyString(), any());

        // when
        actionSpy.perform(actionContext);

        // then - putIfAbsent means existing key should not be overridden
        verify(actionSpy).sendOutput(eq("actionData"), argThat(arg -> {
            @SuppressWarnings("unchecked")
            Map<String, Object> actionData = (Map<String, Object>) arg;
            return explicitCurrentItem.equals(actionData.get("currentItem"));
        }));
    }
}

