/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.domain;

import java.io.File;


/**
 *
 */
public class EasyExtension
{

	private String name;
	private String version;
	private String path;
	private String init;
	private String groovyMainPath;
	private String groovyTestPath;

	public EasyExtension()
	{

	}

	@Override
	public String toString()
	{
		return "EasyExtension [name=" + name + ", version=" + version + "]";
	}

	/**
	 * @return the name
	 */
	public String getName()
	{
		return name;
	}

	/**
	 * @param name
	 *           the name to set
	 */
	public void setName(final String name)
	{
		this.name = name;
	}

	/**
	 * @return the version
	 */
	public String getVersion()
	{
		return version;
	}

	/**
	 * @param version
	 *           the version to set
	 */
	public void setVersion(final String version)
	{
		this.version = version;
	}

	/**
	 * @return the path
	 */
	public String getPath()
	{
		return path;
	}

	/**
	 * @param path
	 *           the path to set
	 */
	public void setPath(final String path)
	{
		this.path = path;
	}

	/**
	 * @return the init
	 */
	public String getInit()
	{
		return init;
	}

	/**
	 * @param init
	 *           the init to set
	 */
	public void setInit(final String init)
	{
		this.init = init;
	}

	/**
	 * @return the groovySrcPath
	 */
	public String getGroovyMainPath()
	{
		return groovyMainPath;
	}

	public String getGroovySrcExtensionPath()
	{
		String groovySrcExtensionPath = getPath();
		final String groovyMainPath = getGroovyMainPath();

		if (groovyMainPath != null && !groovyMainPath.contentEquals(""))
		{
			groovySrcExtensionPath = groovySrcExtensionPath + File.separator + groovyMainPath;
		}

		return groovySrcExtensionPath;
	}

	/**
	 * @param groovyMainPath
	 *           the groovyMainPath to set
	 */
	public void setGroovyMainPath(final String groovyMainPath)
	{
		this.groovyMainPath = groovyMainPath;
	}

	/**
	 * @return the groovyTestPath
	 */
	public String getGroovyTestPath()
	{
		return groovyTestPath;
	}

	/**
	 * @param groovyTestPath
	 *           the groovyTestPath to set
	 */
	public void setGroovyTestPath(final String groovyTestPath)
	{
		this.groovyTestPath = groovyTestPath;
	}

}
