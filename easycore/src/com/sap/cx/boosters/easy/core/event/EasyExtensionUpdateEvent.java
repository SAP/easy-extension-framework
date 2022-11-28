/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.event;

import de.hybris.platform.servicelayer.event.ClusterAwareEvent;
import de.hybris.platform.servicelayer.event.PublishEventContext;
import de.hybris.platform.servicelayer.event.events.AbstractEvent;

import com.sap.cx.boosters.easy.core.enums.UpdateEventType;


/**
 * Cluster Aware Event to hold repo configuration params
 */
public class EasyExtensionUpdateEvent extends AbstractEvent implements ClusterAwareEvent
{


	private String repoCode;

	private String extensionId;

	private final String clusterId;
	private final UpdateEventType eventType;
	private String eventOwner;
	private String globalDeploymentId;

	public EasyExtensionUpdateEvent(final String clusterId, final UpdateEventType eventType, final String repoCode)
	{
		super();
		this.clusterId = clusterId;
		this.eventType = eventType;
		this.repoCode = repoCode;
	}

	/**
	 * Default constructor
	 */
	public EasyExtensionUpdateEvent(final String clusterId, final UpdateEventType eventType, final String repoCode,
									final String eventOwner, final String globalDeploymentId)
	{
		this(clusterId, eventType, repoCode);
		this.eventOwner = eventOwner;
		this.globalDeploymentId = globalDeploymentId;
	}

	@Override
	public boolean canPublish(final PublishEventContext publishEventContext)
	{
		return true;
	}

	/**
	 * @return the clusterId
	 */
	public String getClusterId()
	{
		return clusterId;
	}

	/**
	 * @return the eventType
	 */
	public UpdateEventType getEventType()
	{
		return eventType;
	}

	/**
	 * @return the repoCode
	 */
	public String getRepoCode()
	{
		return repoCode;
	}

	/**
	 * @return the user id of the user who published the event
	 */
	public String getEventOwner() {
		return eventOwner;
	}

	public String getGlobalDeploymentId() {
		return globalDeploymentId;
	}

	public void setExtensionId(String extensionId) {
		this.extensionId = extensionId;
	}

	public String getExtensionId() {
		return extensionId;
	}
}
