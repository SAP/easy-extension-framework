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
	private String userId;
	private String password;
	private String clusterId;
	private UpdateEventType eventType;
	private String eventOwner;

	private String globalDeploymentId;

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
	 * @return the userId
	 */
	public String getUserId()
	{
		return userId;
	}

	/**
	 * @return the password
	 */
	public String getPassword()
	{
		return password;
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

	public void setClusterId(String clusterId) {
		this.clusterId = clusterId;
	}

	public void setEventType(UpdateEventType eventType) {
		this.eventType = eventType;
	}

	public void setEventOwner(String eventOwner) {
		this.eventOwner = eventOwner;
	}

	public void setGlobalDeploymentId(String globalDeploymentId) {
		this.globalDeploymentId = globalDeploymentId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}

	public void setPassword(String password) {
		this.password = password;
	}
}
