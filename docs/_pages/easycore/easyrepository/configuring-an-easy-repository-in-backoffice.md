---
title: Configure an Easy Repository in Backoffice
---

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***


## Configuring a Local Repository 
> <span style="color:red">**Note:** &#9888; Only for the development purpose</span>

Easy Repositories can be configured from `SAP Commerce Backoffice` application. You can find dedicated section in Navigation Pane: `Easy > Easy Core > Repositories`

Here you can find list of all configured repositories. To add new one, use standard Backoffice approach, by clicking `v` icon adjacent to `+`, this list type of repositories to create. Select `Local Repository`.

![Easy Repository Navigation in Backoffice]({{ site.baseurl }}/assets/images/easy-repository/backoffice-local-repository-navigation.png)

Selecting the Git Repository Opens the Wizard 
![Backoffice CReate Git Repository Wizard]({{ site.baseurl }}/assets/images/easy-repository/backoffice-local-repository-wizard.png)

The Wizard contains a form having following form fields:

| Property      | Required       | Comments      |
| ------------- | ------------- | ------------- |
| **Code**| Yes | Local repository code - user friendly - alphanumeric|
| **Name**| Yes | Local repository name - user friendly|
| **Source Location**| Yes | File system path on your computer pointing to the directory where your easy extensions exist|

Fill in the details on the form displayed on wizard.There is button with `Finish` label, that will check if the source location is valid. After confirmation it will save data, otherwise shows error.

## Configuring a Git Repository

Easy Repositories can be configured from `SAP Commerce Backoffice` application. You can find dedicated section in Navigation Pane: `Easy > Easy Core > Repositories`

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

> GitHub allows to generate **Personal Access Token** to access repositories. That should be used in a way that `username` is empty and token is inserted to `secret` field.