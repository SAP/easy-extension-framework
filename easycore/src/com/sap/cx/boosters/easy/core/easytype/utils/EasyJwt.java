/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.easytype.utils;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;


/**
 * JWT wrapper for Easy
 */
public class EasyJwt
{
	private boolean valid;
	private String token;
	private Map<String, String> claims;
	private Date expireTime;

	public EasyJwt()
	{
		valid = false;
		token = "";
		claims = new HashMap<>();
	}

	public boolean isValid()
	{
		return valid;
	}

	public void setValid(final boolean valid)
	{
		this.valid = valid;
	}

	public String getToken()
	{
		return token;
	}

	public void setToken(final String token)
	{
		this.token = token;
	}

	public Map<String, String> getClaims()
	{
		return claims;
	}

	public void setClaims(final Map<String, String> claims)
	{
		this.claims = claims;
	}

	public Date getExpireTime()
	{
		return expireTime;
	}

	public void setExpireTime(final Date expireTime)
	{
		this.expireTime = expireTime;
	}
}
