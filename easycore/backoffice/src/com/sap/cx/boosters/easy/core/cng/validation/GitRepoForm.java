/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.cng.validation;

import javax.validation.constraints.NotBlank;

import com.sap.cx.boosters.easy.core.model.RepositoryModel;


/**
 * Backoffice {@link RepositoryModel} validation form.
 */
public class GitRepoForm
{
    @NotBlank
    private String code;
    @NotBlank
    private String name;
    @NotBlank
    @org.hibernate.validator.constraints.URL
    private String URL;
    @NotBlank
    private String branch;
    private String login;
    private String secret;
    private Boolean validated;

    /**
     * @return the code
     */
    public String getCode()
    {
        return code;
    }

    /**
     * @param code
     *           the code to set
     */
    public void setCode(final String code)
    {
        this.code = code;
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
     * @return the uRL
     */
    public String getURL()
    {
        return URL;
    }

    /**
     * @param uRL
     *           the uRL to set
     */
    public void setURL(final String uRL)
    {
        URL = uRL;
    }

    /**
     * @return the branch
     */
    public String getBranch()
    {
        return branch;
    }

    /**
     * @param branch
     *           the branch to set
     */
    public void setBranch(final String branch)
    {
        this.branch = branch;
    }

    /**
     * @return the login
     */
    public String getLogin()
    {
        return login;
    }

    /**
     * @param login
     *           the login to set
     */
    public void setLogin(final String login)
    {
        this.login = login;
    }

    /**
     * @return the secret
     */
    public String getSecret()
    {
        return secret;
    }

    /**
     * @param secret
     *           the secret to set
     */
    public void setSecret(final String secret)
    {
        this.secret = secret;
    }

    /**
     * @return the validated
     */
    public Boolean getValidated()
    {
        return validated;
    }

    /**
     * @param validated
     *           the validated to set
     */
    public void setValidated(final Boolean validated)
    {
        this.validated = validated;
    }


}
