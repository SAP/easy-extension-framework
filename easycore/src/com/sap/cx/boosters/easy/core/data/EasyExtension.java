/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EasyExtension {

    private String groupId;
    private String id;
    private String name;
    private String description;
    private String thumbnail;
    private String path;
    private String init;
    private String groovyMainPath;
    private String groovyTestPath;
    private String documentation;
    private String vendor;
    private String repoCode;
    private String lastInstalledRevision;
    private String lastEventStatus;
    private String configurationSchema;
    private Object version;
    private Object easyVersion;
    private Object revision;
    private Boolean installed;
    private Boolean orphaned;
    private Boolean system;
    private Boolean systemLocked;
    private Boolean localRepo;
    private Integer progressPercentage;
    private Set<String> tags;
    private Set<String> authors;
    private Map<String, Object> requires;
    private Map<String, Object> configuration;

    private EasyExtension() {
    }

    public static EasyExtension instance() {
        return new EasyExtension();
    }

    public EasyExtension withGroupId(final String val) {
        this.groupId = val;
        return this;
    }

    public EasyExtension withId(final String val) {
        this.id = val;
        return this;
    }

    public EasyExtension withName(final String val) {
        this.name = val;
        return this;
    }

    public EasyExtension withDescription(final String val) {
        this.description = val;
        return this;
    }

    public EasyExtension withThumbnail(final String val) {
        this.thumbnail = val;
        return this;
    }

    public EasyExtension withPath(final String val) {
        this.path = val;
        return this;
    }

    public EasyExtension withInit(final String val) {
        this.init = val;
        return this;
    }

    public EasyExtension withGroovyMainPath(final String val) {
        this.groovyMainPath = val;
        return this;
    }

    public EasyExtension withGroovyTestPath(final String val) {
        this.groovyTestPath = val;
        return this;
    }

    public EasyExtension withDocumentation(final String val) {
        this.documentation = val;
        return this;
    }

    public EasyExtension withVendor(final String val) {
        this.vendor = val;
        return this;
    }

    public EasyExtension withRepoCode(final String val) {
        this.repoCode = val;
        return this;
    }

    public EasyExtension withLastInstalledRevision(final String val) {
        this.lastInstalledRevision = val;
        return this;
    }

    public EasyExtension withVersion(final Object val) {
        this.version = val;
        return this;
    }

    public EasyExtension withEasyVersion(final Object val) {
        this.easyVersion = val;
        return this;
    }

    public EasyExtension withRevision(final Object val) {
        this.revision = val;
        return this;
    }

    public EasyExtension withInstalled(final boolean val) {
        this.installed = val;
        return this;
    }

    public EasyExtension withOrphaned(final boolean val) {
        this.orphaned = val;
        return this;
    }

    public EasyExtension withSystem(final boolean val) {
        this.system = val;
        return this;
    }

    public EasyExtension withSystemLocked(final boolean val) {
        this.systemLocked = val;
        return this;
    }

    public EasyExtension withLocalRepo(final boolean val) {
        this.localRepo = val;
        return this;
    }

    public EasyExtension withTags(final Set<String> val) {
        this.tags = val;
        return this;
    }

    public EasyExtension withAuthors(final Set<String> val) {
        this.authors = val;
        return this;
    }

    public EasyExtension withRequires(final Map<String, Object> val) {
        this.requires = val;
        return this;
    }

    public EasyExtension withConfiguration(final Map<String, Object> val) {
        this.configuration = val;
        return this;
    }

    public EasyExtension withConfigurationSchema(final Map<String, Object> val) {
        this.configurationSchema = val == null ? null : val.toString();
        return this;
    }

    public String getGroupId() {
        return groupId;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getThumbnail() {
        return thumbnail;
    }

    public String getPath() {
        return path;
    }

    public String getInit() {
        return init;
    }

    public String getGroovyMainPath() {
        return groovyMainPath;
    }

    public String getGroovyTestPath() {
        return groovyTestPath;
    }

    public String getDocumentation() {
        return documentation;
    }

    public String getVendor() {
        return vendor;
    }

    public String getRepoCode() {
        return repoCode;
    }

    public String getLastInstalledRevision() {
        return lastInstalledRevision;
    }

    public String getLastEventStatus() {
        return lastEventStatus;
    }

    public String getConfigurationSchema() {
        return configurationSchema;
    }

    public Object getVersion() {
        return version;
    }

    public Object getEasyVersion() {
        return easyVersion;
    }

    public Object getRevision() {
        return revision;
    }

    public Boolean getInstalled() {
        return installed;
    }

    public Boolean getOrphaned() {
        return orphaned;
    }

    public Boolean getSystem() {
        return system;
    }

    public Boolean getSystemLocked() {
        return systemLocked;
    }

    public Boolean getLocalRepo() {
        return localRepo;
    }

    public Integer getProgressPercentage() {
        return progressPercentage;
    }

    public Set<String> getTags() {
        return tags;
    }

    public Set<String> getAuthors() {
        return authors;
    }

    public Map<String, Object> getRequires() {
        return requires;
    }

    public Map<String, Object> getConfiguration() {
        return configuration;
    }

    public void setPath(final String val) {
        this.path = val;
    }

    public void setLastEventStatus(final String val) {
        this.lastEventStatus = val;
    }

    public void setProgressPercentage(final int val) {
        this.progressPercentage = val;
    }

    public void setRequires(final Map<String, Object> val) {
        this.requires = val;
    }

    public void setInstalled(final Boolean val) {
        this.installed = val;
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof EasyExtension other)) {
            return false;
        }
        return Objects.equals(groupId, other.groupId)
                && Objects.equals(id, other.id)
                && Objects.equals(name, other.name)
                && Objects.equals(description, other.description)
                && Objects.equals(thumbnail, other.thumbnail)
                && Objects.equals(documentation, other.documentation)
                && Objects.equals(vendor, other.vendor)
                && Objects.equals(version, other.version)
                && Objects.equals(easyVersion, other.easyVersion)
                && Objects.equals(requires, other.requires)
                && Objects.equals(authors, other.authors)
                && Objects.equals(tags, other.tags);
    }

    @Override
    public int hashCode() {
        return Objects.hash(groupId, id, name, description, thumbnail, documentation, vendor,
                version, easyVersion, requires, authors, tags);
    }

    @Override
    public String toString() {
        return "EasyExtension{id='" + id + "', groupId='" + groupId + "', name='" + name + "'}";
    }
}
