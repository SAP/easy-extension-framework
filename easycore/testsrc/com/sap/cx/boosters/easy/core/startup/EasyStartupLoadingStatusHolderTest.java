package com.sap.cx.boosters.easy.core.startup;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@UnitTest
public class EasyStartupLoadingStatusHolderTest {

    private final EasyStartupLoadingStatusHolder holder = new EasyStartupLoadingStatusHolder();

    @Test
    public void getInitialValue() {
        assertFalse(holder.isEasyStartupLoadExecuted());
    }

    @Test
    public void getUpdatedTrueValue() {
        holder.setEasyStartupLoadExecuted(true);
        assertTrue(holder.isEasyStartupLoadExecuted());
    }

    @Test
    public void getUpdatedFalseValue() {
        holder.setEasyStartupLoadExecuted(false);
        assertFalse(holder.isEasyStartupLoadExecuted());
    }

}