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


	private String repoURL;
	private String repoBranch;
	private String ClusterId;
	private UpdateEventType eventType;

	/**
	 * Empty constructor
	 */
	public EasyExtensionUpdateEvent(final String clusterId, final UpdateEventType eventType)
	{
		super();
		this.ClusterId = clusterId;
		this.eventType = eventType;
	}

	/**
	 * Default constructor
	 */
	public EasyExtensionUpdateEvent(final String clusterId, final UpdateEventType eventType, final String repoURL,
			final String repoBranch)
	{
		this(clusterId, eventType);
		this.repoURL = repoURL;
		this.repoBranch = repoBranch;
	}

	/**
	 * @return the repoURL
	 */
	public String getRepoURL()
	{
		return repoURL;
	}

	/**
	 * @param repoURL
	 *           the repoURL to set
	 */
	public void setRepoURL(final String repoURL)
	{
		this.repoURL = repoURL;
	}

	/**
	 * @return the repoBranch
	 */
	public String getRepoBranch()
	{
		return repoBranch;
	}

	/**
	 * @param repoBranch
	 *           the repoBranch to set
	 */
	public void setRepoBranch(final String repoBranch)
	{
		this.repoBranch = repoBranch;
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
		return ClusterId;
	}

	/**
	 * @param clusterId
	 *           the clusterId to set
	 */
	public void setClusterId(final String clusterId)
	{
		ClusterId = clusterId;
	}

	/**
	 * @return the eventType
	 */
	public UpdateEventType getEventType()
	{
		return eventType;
	}

	/**
	 * @param eventType
	 *           the eventType to set
	 */
	public void setEventType(final UpdateEventType eventType)
	{
		this.eventType = eventType;
	}

}
