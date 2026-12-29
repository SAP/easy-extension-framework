/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans;

/**
 * Knows what the <code>EasyBeans.groovy</code> of an extension has changed in the beans of others, and takes it back.
 * <p>
 * Each node has its own beans, so each node calls it.
 */
public interface ExtensionBeansHandler {

    /**
     * Called before <code>EasyBeans.groovy</code> runs.
     *
     * @param extensionId the id of the extension
     */
    void startLoading(String extensionId);

    /**
     * Called after <code>EasyBeans.groovy</code> has run. What an earlier version of the extension has changed, and this
     * one does not, is taken back. After a failure, what is new is taken back.
     *
     * @param extensionId the id of the extension
     * @param successful  <code>false</code> if the script failed
     */
    void finishLoading(String extensionId, boolean successful);

    /**
     * Takes back all changes of an extension that is uninstalled.
     *
     * @param extensionId the id of the extension
     */
    void unload(String extensionId);

}
