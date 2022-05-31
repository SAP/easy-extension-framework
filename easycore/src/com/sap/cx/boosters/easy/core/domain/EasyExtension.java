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
	private String id;
	private String version;
	private String name;
	private String icon;
	private String description;
	private String path;
	private String init;
	private String groovyMainPath;
	private String groovyTestPath;

	@Generated("SparkTools")
	private EasyExtension(final Builder builder)
	{
		this.id = builder.id;
		this.version = builder.version;
		this.name = builder.name;
		this.icon = builder.icon;
		this.description = builder.description;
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
		return "EasyExtension [id=" + id + ", version=" + version + "]";
	}

	/**
	 * @return the id
	 */
	public String getId()
	{
		return id;
	}

	/**
	 * @param id
	 *           the id to set
	 */
	public void setId(final String name)
	{
		this.id = id;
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
	 * @return the icon
	 */
	public String getIcon()
	{
		return icon;
	}

	/**
	 * @param icon
	 *           the icon to set
	 */
	public void setIcon(final String icon)
	{
		this.icon = icon;
	}

	/**
	 * @return the description
	 */
	public String getDescription()
	{
		return description;
	}

	/**
	 * @param description
	 *           the description to set
	 */
	public void setDescription(final String description)
	{
		this.description = description;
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
		private String id;
		private String version;
		private String name;
		private String icon;
		private String description;
		private String path;
		private String init;
		private String groovyMainPath;
		private String groovyTestPath;

		private Builder()
		{
		}

		public Builder withId(final String id)
		{
			this.id = id;
			return this;
		}

		public Builder withVersion(final String version)
		{
			this.version = version;
			return this;
		}

		public Builder withName(final String name)
		{
			this.name = name;
			return this;
		}

		public Builder withIcon(final String icon)
		{
			if (icon == null)
			{
				this.icon = "/static/img/easy.png";
			}
			else
			{
				this.icon = icon;
			}
			return this;
		}

		public Builder withDescription(final String description)
		{
			this.description = description;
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
