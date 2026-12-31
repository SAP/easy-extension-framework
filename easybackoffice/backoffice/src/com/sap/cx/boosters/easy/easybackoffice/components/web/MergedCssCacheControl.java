/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.cockpitng.core.persistence.packaging.WidgetResourceLocator;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * The styles of all widgets are in one file, and its address never changes. The Backoffice lets the browser keep it for days, so the style of a new widget
 * would be missing. This makes the browser ask for it when the page is loaded.
 */
public class MergedCssCacheControl implements WidgetResourceLocator {

    private static final String MERGED_CSS = "_cngpreload.css";

    @Override
    public boolean isApplicableTo(final HttpServletRequest request, final ServletConfig config) {
        return request.getRequestURI() != null && request.getRequestURI().endsWith(MERGED_CSS);
    }

    @Override
    public boolean apply(final HttpServletRequest request, final HttpServletResponse response, final ServletConfig config) {
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Expires", "0");
        // Only the headers. The Backoffice writes the content.
        return false;
    }

}
