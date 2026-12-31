/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.labels;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.zkoss.util.resource.LabelLocator2;
import org.zkoss.util.resource.Labels;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

/**
 * The type Easy resources label locator.
 */
public class EasyResourcesLabelLocator implements LabelLocator2 {

    private static final Logger LOG = LoggerFactory.getLogger(EasyResourcesLabelLocator.class);
    private String location;
    private String name;
    private String extensionId;
    private volatile boolean active = true;

    /**
     * Registers this label locator. Should be specified as init-method if this will be registered as a spring bean.
     */
    public void init() {
        Labels.register(this);
    }


    /**
     * Sets location.
     *
     * @param location the location
     */
    public void setLocation(final String location) {
        this.location = location;
    }

    /**
     * Gets location.
     *
     * @return the location
     */
    public String getLocation() {
        return location;
    }

    /**
     * Sets name.
     *
     * @param name the name
     */
    public void setName(final String name) {
        this.name = name;
    }

    /**
     * Gets name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * @return the id of the easy extension that the labels belong to
     */
    public String getExtensionId() {
        return extensionId;
    }

    public void setExtensionId(final String extensionId) {
        this.extensionId = extensionId;
    }

    /**
     * @param active false if the extension is uninstalled, or its labels are in another directory now
     */
    public void setActive(final boolean active) {
        this.active = active;
    }

    @Override
    public InputStream locate(final Locale locale) {
        if (!active) {
            return null;
        }
        final var resourceName = new StringBuilder(location);
        if (!this.location.endsWith("/")) {
            resourceName.append('/');
        }
        resourceName.append(this.name);

        if (locale != null) {
            resourceName.append('_').append(toIso3166String(locale)).append(".properties");

        } else {
            resourceName.append(".properties");
        }
        try {
            var resourcePath = Path.of(resourceName.toString());
            if (Files.exists(resourcePath)) {
                return Files.newInputStream(resourcePath);
            } else {
                LOG.info("Cannot find labels resource: {}", resourceName);
            }
        } catch (IOException e) {
            LOG.debug("Cannot load labels from resource: {}", resourceName);
        }
        return null;
    }

    /**
     * Returns "UTF-8".
     */
    @Override
    public String getCharset() {
        return "UTF-8";
    }

    private String toIso3166String(final Locale locale) {
        if (locale == null) {
            return null;
        }
        return locale.toLanguageTag().replace('-', '_');
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (null != o && o.getClass().equals(this.getClass())) {
            EasyResourcesLabelLocator that = (EasyResourcesLabelLocator) o;
            return location.equals(that.location) && name.equals(that.name);
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return Objects.hash(location, name);
    }
}
