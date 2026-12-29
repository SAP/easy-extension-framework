package com.sap.cx.boosters.easy.core.startup;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class EasyStartupLoadingStatusHolder {

    private final CountDownLatch finished = new CountDownLatch(1);

    private volatile boolean easyStartupLoadExecuted = false;

    public void setEasyStartupLoadExecuted(final boolean easyStartupLoadExecuted) {
        this.easyStartupLoadExecuted = easyStartupLoadExecuted;
    }

    public boolean isEasyStartupLoadExecuted() {
        return easyStartupLoadExecuted;
    }

    /**
     * Tells that the loading has ended, with or without failures.
     */
    public void setEasyStartupLoadFinished() {
        finished.countDown();
    }

    /**
     * Waits until the loading has ended.
     *
     * @param timeoutSeconds the longest time to wait
     * @return false if it has not ended in this time
     * @throws InterruptedException if the thread is interrupted
     */
    public boolean awaitEasyStartupLoadFinished(final long timeoutSeconds) throws InterruptedException {
        return finished.await(timeoutSeconds, TimeUnit.SECONDS);
    }
}
