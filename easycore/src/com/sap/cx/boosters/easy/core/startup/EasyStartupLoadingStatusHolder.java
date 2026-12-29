package com.sap.cx.boosters.easy.core.startup;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class EasyStartupLoadingStatusHolder {

    private final CountDownLatch finished = new CountDownLatch(1);

    private final Set<String> loadedExtensions = ConcurrentHashMap.newKeySet();

    private volatile boolean easyStartupLoadExecuted = false;

    public void setEasyStartupLoadExecuted(final boolean easyStartupLoadExecuted) {
        this.easyStartupLoadExecuted = easyStartupLoadExecuted;
    }

    public boolean isEasyStartupLoadExecuted() {
        return easyStartupLoadExecuted;
    }

    public void addLoadedExtension(final EasyExtensionModel extension) {
        loadedExtensions.add(key(extension));
    }

    /**
     * Tells if the extension was loaded on the startup of this node.
     */
    public boolean isExtensionLoaded(final EasyExtensionModel extension) {
        return loadedExtensions.contains(key(extension));
    }

    private static String key(final EasyExtensionModel extension) {
        return extension.getGroupId() + ":" + extension.getId();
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
