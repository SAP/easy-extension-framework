package com.sap.cx.boosters.easy.core.domain;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

import javax.annotation.Generated;


/**
 * POJO Repository representation
 */
public class Repository implements Serializable
{

	/** Default serialVersionUID value. */

	private static final long serialVersionUID = 1L;
	private String code;
	private String name;
	private String url;
	private String branch;
	private String login;
	private Boolean validated;
	private String location;
	private List<EasyExtension> extensions;

	@Generated("SparkTools")
	private Repository(final Builder builder)
	{
		this.code = builder.code;
		this.name = builder.name;
		this.url = builder.URL;
		this.branch = builder.branch;
		this.login = builder.login;
		this.validated = builder.validated;
		this.location = builder.location;
		this.extensions = builder.extensions;
	}

	public Repository()
	{
		// default constructor
	}

	public void setCode(final String code)
	{
		this.code = code;
	}

	public String getCode()
	{
		return code;
	}

	public void setName(final String name)
	{
		this.name = name;
	}

	public String getName()
	{
		return name;
	}

	public void setURL(final String URL)
	{
		this.url = URL;
	}

	public String getURL()
	{
		return url;
	}

	public void setBranch(final String branch)
	{
		this.branch = branch;
	}

	public String getBranch()
	{
		return branch;
	}

	public void setLogin(final String login)
	{
		this.login = login;
	}

	public String getLogin()
	{
		return login;
	}

	public void setValidated(final Boolean validated)
	{
		this.validated = validated;
	}

	public Boolean getValidated()
	{
		return validated;
	}

	public void setLocation(final String location)
	{
		this.location = location;
	}

	public String getLocation()
	{
		return location;
	}

	public void setExtensions(final List<EasyExtension> extensions)
	{
		this.extensions = extensions;
	}

	public List<EasyExtension> getExtensions()
	{
		return extensions;
	}

	@Generated("SparkTools")
	public static Builder builder()
	{
		return new Builder();
	}

	@Generated("SparkTools")
	public static final class Builder
	{
		private String code;
		private String name;
		private String URL;
		private String branch;
		private String login;
		private Boolean validated;
		private String location;
		private List<EasyExtension> extensions = Collections.emptyList();

		private Builder()
		{
		}

		public Builder withCode(final String code)
		{
			this.code = code;
			return this;
		}

		public Builder withName(final String name)
		{
			this.name = name;
			return this;
		}

		public Builder withURL(final String URL)
		{
			this.URL = URL;
			return this;
		}

		public Builder withBranch(final String branch)
		{
			this.branch = branch;
			return this;
		}

		public Builder withLogin(final String login)
		{
			this.login = login;
			return this;
		}

		public Builder withValidated(final Boolean validated)
		{
			this.validated = validated;
			return this;
		}

		public Builder withLocation(final String location)
		{
			this.location = location;
			return this;
		}

		public Builder withExtensions(final List<EasyExtension> extensions)
		{
			this.extensions = extensions;
			return this;
		}

		public Repository build()
		{
			return new Repository(this);
		}
	}


}