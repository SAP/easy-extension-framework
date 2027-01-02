package de.hybris.platform.hac.data;

import com.sap.cx.boosters.easy.core.enums.EasyEventType;

import java.util.Set;

public class InstallerRequestWsDto {

    private EasyEventType eventType;

    private String repository;

    private boolean async;

    private String extension;

    private String configuration;

    private String release;

    /** The ids of extensions that are left out when all extensions of a repository are installed */
    private Set<String> excludedExtensions = Set.of();

    /** Settings that are not in the configuration, because they are secret, and keep their stored value */
    private Set<String> keptSettings = Set.of();

    public String getRepository() {
        return repository;
    }

    public void setRepository(String repository) {
        this.repository = repository;
    }

    public boolean isAsync() {
        return async;
    }

    public void setAsync(boolean async) {
        this.async = async;
    }

    public String getExtension() {
        return extension;
    }

    public void setExtension(String extension) {
        this.extension = extension;
    }

    public String getConfiguration() {
        return configuration;
    }

    public void setConfiguration(String configuration) {
        this.configuration = configuration;
    }

    public String getRelease() {
        return release;
    }

    public void setRelease(String release) {
        this.release = release;
    }

    public Set<String> getKeptSettings() {
        return keptSettings;
    }

    public void setKeptSettings(final Set<String> keptSettings) {
        this.keptSettings = keptSettings;
    }

    public Set<String> getExcludedExtensions() {
        return excludedExtensions;
    }

    public void setExcludedExtensions(final Set<String> excludedExtensions) {
        this.excludedExtensions = null == excludedExtensions ? Set.of() : excludedExtensions;
    }

    public EasyEventType getEventType() {
        return eventType;
    }

    public void setEventType(EasyEventType eventType) {
        this.eventType = eventType;
    }

    @Override
    public String toString() {
        return "InstallerRequestWsDto{" +
                "eventType=" + eventType +
                ", repository='" + repository + '\'' +
                (null != extension ? ", extension='" + extension + '\'' : "") +
                (null != configuration ? ", configuration with " + configuration.length() + " characters" : "") +
                (excludedExtensions.isEmpty() ? "" : ", excludedExtensions=" + excludedExtensions) +
                '}';
    }
}
