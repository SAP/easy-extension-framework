/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.domain;

import java.nio.file.Paths;

import javax.annotation.Generated;

import org.apache.commons.lang3.StringUtils;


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

	@Generated("SparkTools")
	private EasyExtension(final Builder builder)
	{
		this.name = builder.name;
		this.version = builder.version;
		this.path = builder.path;
		this.init = builder.init;
		this.groovyMainPath = builder.groovyMainPath;
		this.groovyTestPath = builder.groovyTestPath;
	}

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
		final String gMainPath = getGroovyMainPath();

		if (StringUtils.isNotBlank(gMainPath))
		{
			groovySrcExtensionPath = Paths.get(groovySrcExtensionPath, gMainPath).toString();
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

	@Generated("SparkTools")
	public static Builder builder()
	{
		return new Builder();
	}

	@Generated("SparkTools")
	public static final class Builder
	{
		private String name;
		private String version;
		private String path;
		private String init;
		private String groovyMainPath;
		private String groovyTestPath;

		private Builder()
		{
		}

		public Builder withName(final String name)
		{
			this.name = name;
			return this;
		}

		public Builder withVersion(final String version)
		{
			this.version = version;
			return this;
		}

		public Builder withPath(final String path)
		{
			this.path = path;
			return this;
		}

		public Builder withInit(final String init)
		{
			this.init = init;
			return this;
		}

		public Builder withGroovyMainPath(final String groovyMainPath)
		{
			this.groovyMainPath = groovyMainPath;
			return this;
		}

		public Builder withGroovyTestPath(final String groovyTestPath)
		{
			this.groovyTestPath = groovyTestPath;
			return this;
		}

		public EasyExtension build()
		{
			return new EasyExtension(this);
		}
	}

}
