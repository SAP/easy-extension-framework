---
title: Easy Repository
---

An Easy Repository is a bundled container of many easy extensions. There can be many repository types possible, for example:
- A file system directory, 
- A Git repository,
- A blob store
- A FTP directory, etc.

Currently, following type of repositories are supported in Easy Extension Framework:
- ***Local Repository*** - Refers to a file system directory (<span style="color:red">&#9888;</span> Only for the development purpose)
- ***Git Repository*** - Refers to a remote Git Repository.

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

## Structure of the Easy Repository
The Easy Repository is the container directory at a location that has one or more easy extensions. Below are the examples of local and git easy repositories:

<center>![Easy Local Repository]({{ site.baseurl }}/assets/images/easy-repository/easy-local-repository.png)</center>

<center><u>Figure | Easy Local Repository</u></center>

<center>![Easy Git Repository]({{ site.baseurl }}/assets/images/easy-repository/easy-git-repository.png)</center>

<center><u>Figure | Easy Git Repository</u></center>


## Configuring a Local Repository in Backoffice 
> <span style="color:red">**Note:** &#9888; Only for the development purpose</span>

Easy Repositories can be configured from `SAP Commerce Backoffice` application or by ImpEx. You can find dedicated section in Navigation Pane: `Easy > Easy Core > Repositories`

Here you can find list of all configured repositories. To add new one, use standard Backoffice approach, by clicking `v` icon adjacent to `+`, this list type of repositories to create. Select `Local Repository`.

![Easy Repository Navigation in Backoffice]({{ site.baseurl }}/assets/images/easy-repository/backoffice-local-repository-navigation.png)

Selecting the Git Repository Opens the Wizard 
![Backoffice CReate Git Repository Wizard]({{ site.baseurl }}/assets/images/easy-repository/backoffice-local-repository-wizard.png)

Fill in the details on the form displayed on wizard.There is button with `Finish` label, that will check if GIT configuration is valid. After confirmation it will save data, otherwise shows error.

| Property      | Required       | Comments      |
| ------------- | ------------- | ------------- |
| **Code**| Yes | Local repository code - user friendly - alphanumeric|
| **Name**| Yes | Local repository name - user friendly|
| **Source Location**| Yes | File system path on your computer pointing to the directory where your easy extensions exist|

There is publicly available sample repository that contains sample *Easy extensions* for testing purpose [here](https://github.com/SAP-samples/easy-extension-samples).

> GitHub allows to generate **Personal Access Token** to access repositories. That should be used in a way that `username` is empty and token is inserted to `secret` field.

## Configuring a Git Repository in Backoffice

Easy Repositories can be configured from `SAP Commerce Backoffice` application or by ImpEx. You can find dedicated section in Navigation Pane: `Easy > Easy Core > Repositories`

Here you can find list of all configured repositories. To add new one, use standard Backoffice approach, by clicking `v` icon adjacent to `+`, this list type of repositories to create. Select `Git Repository`.

![Easy Repository Navigation in Backoffice]({{ site.baseurl }}/assets/images/easy-repository/backoffice-repository-navigation.png)

Selecting the Git Repository Opens the Wizard 
![Backoffice CReate Git Repository Wizard]({{ site.baseurl }}/assets/images/easy-repository/backoffice-git-repository-wizard.png)

Fill in the details on the form displayed on wizard.There is button with `Finish` label, that will check if GIT configuration is valid. After confirmation it will save data, otherwise shows error.

| Property      | Required       | Comments      |
| ------------- | ------------- | ------------- |
| **Code**| Yes | Git repository code - user friendly - alphanumeric|
| **Name**| Yes | Git repository name - user friendly|
| **Git URL**| Yes | Git repository URL starting from `https`|
| **Git Branch** | Yes | Git repository branch, which will be cloned |
| **Login** | No | Git repository credential, login field |
| **Secret** | No | Git repository credential, secret field |

There is publicly available sample repository that contains sample *Easy extensions* for testing purpose [here](https://github.com/SAP-samples/easy-extension-samples).

> GitHub allows to generate **Personal Access Token** to access repositories. That should be used in a way that `username` is empty and token is inserted to `secret` field.