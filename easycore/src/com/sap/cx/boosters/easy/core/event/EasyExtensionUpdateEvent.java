/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.event;

import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import de.hybris.platform.servicelayer.event.ClusterAwareEvent;
import de.hybris.platform.servicelayer.event.PublishEventContext;
import de.hybris.platform.servicelayer.event.events.AbstractEvent;


/**
 * Cluster Aware Event to hold repo configuration params
 */
public class EasyExtensionUpdateEvent extends AbstractEvent implements ClusterAwareEvent {


    private final String clusterId;
    private final UpdateEventType eventType;
    private final String repoCode;
    private String extensionId;
    private String eventOwner;
    private String globalDeploymentId;

    /**
     * Instantiates a new Easy extension update event.
     *
     * @param clusterId the cluster id
     * @param eventType the event type
     * @param repoCode  the repo code
     */
    public EasyExtensionUpdateEvent(final String clusterId, final UpdateEventType eventType, final String repoCode) {
        super();
        this.clusterId = clusterId;
        this.eventType = eventType;
        this.repoCode = repoCode;
    }

    /**
     * Default constructor
     *
     * @param clusterId          the cluster id
     * @param eventType          the event type
     * @param repoCode           the repo code
     * @param eventOwner         the event owner
     * @param globalDeploymentId the global deployment id
     */
    public EasyExtensionUpdateEvent(final String clusterId, final UpdateEventType eventType, final String repoCode,
                                    final String eventOwner, final String globalDeploymentId) {
        this(clusterId, eventType, repoCode);
        this.eventOwner = eventOwner;
        this.globalDeploymentId = globalDeploymentId;
    }

    @Override
    public boolean canPublish(final PublishEventContext publishEventContext) {
        return true;
    }

    /**
     * Gets cluster id.
     *
     * @return the clusterId
     */
    public String getClusterId() {
        return clusterId;
    }

    /**
     * Gets event type.
     *
     * @return the eventType
     */
    public UpdateEventType getEventType() {
        return eventType;
    }

    /**
     * Gets repo code.
     *
     * @return the repoCode
     */
    public String getRepoCode() {
        return repoCode;
    }

    /**
     * Gets event owner.
     *
     * @return the user id of the user who published the event
     */
    public String getEventOwner() {
        return eventOwner;
    }

    /**
     * Gets global deployment id.
     *
     * @return the global deployment id
     */
    public String getGlobalDeploymentId() {
        return globalDeploymentId;
    }

    /**
     * Gets extension id.
     *
     * @return the extension id
     */
    public String getExtensionId() {
        return extensionId;
    }

    /**
     * Sets extension id.
     *
     * @param extensionId the extension id
     */
    public void setExtensionId(String extensionId) {
        this.extensionId = extensionId;
    }
}
