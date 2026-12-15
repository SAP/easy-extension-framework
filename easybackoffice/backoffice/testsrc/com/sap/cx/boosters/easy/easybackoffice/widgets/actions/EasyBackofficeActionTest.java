/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.widgets.actions;

import com.hybris.cockpitng.actions.ActionContext;
import com.hybris.cockpitng.actions.ActionResult;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyBackofficeAction}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("EasyBackofficeAction Unit Tests")
class EasyBackofficeActionTest {

    @InjectMocks
    private EasyBackofficeAction easyBackofficeAction;

    // -----------------------------------------------------------------------
    // perform() – null / missing context data
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("perform() should return ERROR result when context data is null")
    void testPerformReturnsErrorWhenContextDataIsNull() {
        // given
        @SuppressWarnings("unchecked")
        final ActionContext<Object> actionContext = mock(ActionContext.class);
        when(actionContext.getData()).thenReturn(null);

        // when
        final ActionResult<Object> result = easyBackofficeAction.perform(actionContext);

        // then
        assertNotNull(result);
        assertEquals(ActionResult.ERROR, result.getResultCode());
    }

    // -----------------------------------------------------------------------
    // perform() – happy path (parameterised over various parameter maps)
    // -----------------------------------------------------------------------

    @ParameterizedTest(name = "[{index}] params={0} → result must be 'success'")
    @MethodSource("successContextProvider")
    @DisplayName("perform() should return 'success' result when context data is non-null")
    void testPerformReturnsSuccessWhenContextDataIsPresent(
            String scenarioName, Map<String, Object> params) {
        // given
        @SuppressWarnings("unchecked")
        final ActionContext<Object> actionContext = mock(ActionContext.class);
        when(actionContext.getData()).thenReturn(new Object());
        when(actionContext.getParameters()).thenReturn(params);

        final EasyBackofficeAction actionSpy = spy(easyBackofficeAction);
        doNothing().when(actionSpy).sendOutput(anyString(), any());

        // when
        final ActionResult<Object> result = actionSpy.perform(actionContext);

        // then
        assertNotNull(result);
        assertEquals("success", result.getResultCode());
    }

    static Stream<Arguments> successContextProvider() {
        return Stream.of(
                Arguments.of("empty parameters",            new HashMap<>()),
                Arguments.of("with urlGenerator param",     Map.of("urlGenerator", "someBean")),
                Arguments.of("with extra params",           Map.of("urlGenerator", "bean", "extra", "val"))
        );
    }

    // -----------------------------------------------------------------------
    // perform() – output socket content
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("perform() should send 'actionData' output containing contextData as 'currentItem'")
    void testPerformSendsActionDataWithCurrentItem() {
        // given
        @SuppressWarnings("unchecked")
        final ActionContext<Object> actionContext = mock(ActionContext.class);
        final Object testData = "testItem";
        final Map<String, Object> parameters = new HashMap<>();
        parameters.put("urlGenerator", "someBean");
        when(actionContext.getData()).thenReturn(testData);
        when(actionContext.getParameters()).thenReturn(parameters);

        final EasyBackofficeAction actionSpy = spy(easyBackofficeAction);
        doNothing().when(actionSpy).sendOutput(anyString(), any());

        // when
        actionSpy.perform(actionContext);

        // then
        verify(actionSpy).sendOutput(eq("actionData"), argThat(arg -> {
            @SuppressWarnings("unchecked")
            final Map<String, Object> actionData = (Map<String, Object>) arg;
            return testData.equals(actionData.get("currentItem"))
                    && "someBean".equals(actionData.get("urlGenerator"));
        }));
    }

    @Test
    @DisplayName("perform() should NOT override 'currentItem' when it is already present in parameters (putIfAbsent)")
    void testPerformDoesNotOverrideCurrentItemIfAlreadyInParameters() {
        // given – parameters already contain currentItem
        @SuppressWarnings("unchecked")
        final ActionContext<Object> actionContext = mock(ActionContext.class);
        final Object contextData = "contextItem";
        final Object explicitCurrentItem = "explicitItem";
        final Map<String, Object> parameters = new HashMap<>();
        parameters.put("currentItem", explicitCurrentItem);
        when(actionContext.getData()).thenReturn(contextData);
        when(actionContext.getParameters()).thenReturn(parameters);

        final EasyBackofficeAction actionSpy = spy(easyBackofficeAction);
        doNothing().when(actionSpy).sendOutput(anyString(), any());

        // when
        actionSpy.perform(actionContext);

        // then – putIfAbsent means existing key should NOT be overridden
        verify(actionSpy).sendOutput(eq("actionData"), argThat(arg -> {
            @SuppressWarnings("unchecked")
            final Map<String, Object> actionData = (Map<String, Object>) arg;
            return explicitCurrentItem.equals(actionData.get("currentItem"));
        }));
    }

    @Test
    @DisplayName("perform() should send output via the 'actionData' socket (not any other socket)")
    void testPerformUsesCorrectOutputSocket() {
        // given
        @SuppressWarnings("unchecked")
        final ActionContext<Object> actionContext = mock(ActionContext.class);
        when(actionContext.getData()).thenReturn("item");
        when(actionContext.getParameters()).thenReturn(new HashMap<>());

        final EasyBackofficeAction actionSpy = spy(easyBackofficeAction);
        doNothing().when(actionSpy).sendOutput(anyString(), any());

        // when
        actionSpy.perform(actionContext);

        // then
        verify(actionSpy, times(1)).sendOutput(eq("actionData"), any());
        verify(actionSpy, never()).sendOutput(argThat(socket -> !"actionData".equals(socket)), any());
    }
}
