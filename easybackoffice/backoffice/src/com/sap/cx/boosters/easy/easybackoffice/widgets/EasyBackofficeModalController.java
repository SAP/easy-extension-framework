/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.widgets;

import com.hybris.cockpitng.annotations.SocketEvent;
import com.hybris.cockpitng.util.BackofficeSpringUtil;
import com.sap.cx.boosters.easy.easybackoffice.service.SPARedirectUrlGenerator;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.util.Config;
import org.springframework.beans.BeansException;
import org.zkoss.bind.BindUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * The type Easy backoffice modal controller.
 */
public class EasyBackofficeModalController extends AbstractWidgetViewModel {

    public static final String URL_PATTERN = "%s/login?jwtToken=%s&redirect=%s";
    public static final String EASY_SPA_BACKOFFICE_URL = "easy.spabackoffice.url";
    public static final String URL_GENERATOR = "urlGenerator";
    public static final String CURRENT_ITEM = "currentItem";
    public static final String ACTION_DATA = "actionData";
    public static final String MODEL_WIDGET_TITLE_KEY = "modelWidgetTitleKey";
    public static final String MODEL_WIDGET_TITLE = "modelWidgetTitle";
    public static final String JWT_TOKEN_BACKOFFICE = "jwtToken-backoffice";
    public static final String UNKNOWN = "unknown";
    public static final String IFRAME_SRC = "iframeSrc";
    private String iframeSrc;

    /**
     * Gets iframe src.
     *
     * @return the iframe src
     */
    public String getIframeSrc() {
        return iframeSrc;
    }

    /**
     * Configure model.
     *
     * @param actionData the action data
     */
    @SocketEvent(socketId = ACTION_DATA)
    public void configureModel(final Map<String, Object> actionData) {
        setTitle(actionData);
        updateIframeUrl(actionData);
        BindUtils.postNotifyChange(null, null, this, IFRAME_SRC);
    }

    private void updateIframeUrl(Map<String, Object> actionData) {
        if (actionData.containsKey(URL_GENERATOR)) {
            var beanName = actionData.get(URL_GENERATOR).toString();
            Object currentItem = actionData.get(CURRENT_ITEM);
            final String rawToken = (String) JaloSession.getCurrentSession().getAttribute(JWT_TOKEN_BACKOFFICE);
            final String encodedToken = rawToken != null
                    ? URLEncoder.encode(rawToken, StandardCharsets.UTF_8)
                    : "";
            setIframeSrc(String.format(
                    URL_PATTERN,
                    Config.getParameter(EASY_SPA_BACKOFFICE_URL),
                    encodedToken,
                    getRedirectUrl(beanName, currentItem)));
        }

    }

    private String getRedirectUrl(String beanName, Object currentItem) {
        try {
            var urlGenerator = BackofficeSpringUtil.getBean(beanName,
                    SPARedirectUrlGenerator.class);
            return urlGenerator.generateUrl(currentItem);
        } catch (BeansException exception) {
            return UNKNOWN;
        }
    }

    private void setTitle(Map<String, Object> actionData) {
        if (actionData.containsKey(MODEL_WIDGET_TITLE_KEY)) {
            String title = getWidgetInstanceManager().getLabel(actionData.get(MODEL_WIDGET_TITLE_KEY).toString());
            if (null == title && actionData.containsKey(MODEL_WIDGET_TITLE)) {
                title = actionData.get(MODEL_WIDGET_TITLE).toString();
            }
            if (null != title) {
                getWidgetInstanceManager().setTitle(title);
            }
        }
    }

    /**
     * Sets iframe src.
     *
     * @param iframeSrc the iframe src
     */
    public void setIframeSrc(String iframeSrc) {
        this.iframeSrc = iframeSrc;
    }
}
