/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.event;

import de.hybris.platform.core.PK;
import de.hybris.platform.servicelayer.event.ClusterAwareEvent;
import de.hybris.platform.servicelayer.event.events.AbstractEvent;

public class EasyRestRequestToClearCacheEvent extends AbstractEvent implements ClusterAwareEvent
{
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	
	private final PK pk;
	
	public EasyRestRequestToClearCacheEvent(PK pk) {
		this.pk = pk;
	}	
	
	@SuppressWarnings("deprecation")
	@Override
	public boolean publish(int sourceNodeId, int targetNodeId)
	{
		return true;
	}
	
	public PK getPk() {
		return pk;
	}
	
}
