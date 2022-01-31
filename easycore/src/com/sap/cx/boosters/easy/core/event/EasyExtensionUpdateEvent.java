/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.event;

import de.hybris.platform.servicelayer.event.ClusterAwareEvent;
import de.hybris.platform.servicelayer.event.PublishEventContext;
import de.hybris.platform.servicelayer.event.events.AbstractEvent;


/**
 * Cluster Aware Event to hold repo configuration params
 */
public class EasyExtensionUpdateEvent extends AbstractEvent implements ClusterAwareEvent
{


	private String repoURL;
	private String repoBranch;

	/**
	 * Empty constructor
	 */
	public EasyExtensionUpdateEvent()
	{
		super();
		this.repoURL = repoURL;
		this.repoBranch = repoBranch;
	}

	/**
	 * Default constructor
	 */
	public EasyExtensionUpdateEvent(final String repoURL, final String repoBranch)
	{
		super();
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



}
