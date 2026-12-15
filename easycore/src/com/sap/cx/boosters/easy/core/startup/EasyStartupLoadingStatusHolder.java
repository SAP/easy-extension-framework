package com.sap.cx.boosters.easy.core.startup;

public class EasyStartupLoadingStatusHolder {
    private boolean easyStartupLoadExecuted = false;

    public void setEasyStartupLoadExecuted(final boolean easyStartupLoadExecuted) {
        this.easyStartupLoadExecuted = easyStartupLoadExecuted;
    }

    public boolean isEasyStartupLoadExecuted() {
        return easyStartupLoadExecuted;
    }
}
