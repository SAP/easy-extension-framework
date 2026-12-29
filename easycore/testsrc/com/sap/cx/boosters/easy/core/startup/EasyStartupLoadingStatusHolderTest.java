package com.sap.cx.boosters.easy.core.startup;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@UnitTest
class EasyStartupLoadingStatusHolderTest {

    private final EasyStartupLoadingStatusHolder holder = new EasyStartupLoadingStatusHolder();

    @Test
    void initialValue_isFalse() {
        assertFalse(holder.isEasyStartupLoadExecuted());
    }

    @Test
    void setTrue_returnsTrue() {
        holder.setEasyStartupLoadExecuted(true);
        assertTrue(holder.isEasyStartupLoadExecuted());
    }

    @Test
    void setFalse_returnsFalse() {
        holder.setEasyStartupLoadExecuted(true);
        holder.setEasyStartupLoadExecuted(false);
        assertFalse(holder.isEasyStartupLoadExecuted());
    }

    @Test
    void await_endsWhenLoadingHasFinished() throws InterruptedException {
        assertFalse(holder.awaitEasyStartupLoadFinished(0));

        holder.setEasyStartupLoadFinished();

        assertTrue(holder.awaitEasyStartupLoadFinished(0));
    }

    @ParameterizedTest(name = "set({0}) reflects the expected value")
    @ValueSource(booleans = {true, false})
    void set_reflectsExpectedValue(boolean value) {
        holder.setEasyStartupLoadExecuted(value);
        if (value) {
            assertTrue(holder.isEasyStartupLoadExecuted());
        } else {
            assertFalse(holder.isEasyStartupLoadExecuted());
        }
    }
}