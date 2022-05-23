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
	private final String clusterId;
	private final UpdateEventType eventType;

	public EasyExtensionUpdateEvent(final String clusterId, final UpdateEventType eventType)
	{
		super();
		this.repoCode = null;
		this.clusterId = clusterId;
		this.eventType = eventType;
	}

	/**
	 * Default constructor
	 */
	public EasyExtensionUpdateEvent(final String clusterId, final UpdateEventType eventType, final String repoCode)
	{
		this(clusterId, eventType);
		this.repoCode = repoCode;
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
}
