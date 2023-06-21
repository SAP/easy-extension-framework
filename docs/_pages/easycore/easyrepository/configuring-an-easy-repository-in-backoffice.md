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

Here you can find list of all configured repositories. To add new one, use standard Backoffice approach, by:
- Clicking `v` icon adjacent to `+`, this list type of repositories to create. 
- Select `Local Repository`.
  <center><img style="border:1px solid black;" src="{{ site.baseurl }}/assets/images/easy-repository/backoffice-local-repository-navigation.png" alt="Easy Repository Navigation in Backoffice"/></center>
  <center><u><strong>Figure </strong> | Easy Repository Navigation in Backoffice</u></center>

- Selecting the Git Repository Opens the Wizard 
  <center><img style="border:1px solid black;" src="{{ site.baseurl }}/assets/images/easy-repository/backoffice-local-repository-wizard.png" alt="Backoffice CReate Git Repository Wizard"/></center>
  <center><u><strong>Figure</strong> | Backoffice Create Git Repository Wizard</u></center>

- The Wizard displays a form with following form fields:
  
  <u><strong>Table</strong> | Form fields for a <strong>Local</strong> Repository </u>

    | Property      | Required       | Comments      |
    | ------------- | ------------- | ------------- |
    | **Code**| Yes | Local repository code - user friendly - alphanumeric|
    | **Name**| Yes | Local repository name - user friendly|
    | **Source Location**| Yes | File system path on your computer pointing to the directory where your easy extensions exist|

- Fill in the details on the form displayed on wizard.There is button with `Finish` label, that will check if the source location is valid. After confirmation it will save data, otherwise shows error.

## Configuring a Git Repository

Easy Repositories can be configured from `SAP Commerce Backoffice` application. You can find dedicated section in Navigation Pane: `Easy > Easy Core > Repositories`

Here you can find list of all configured repositories. To add new one, use standard Backoffice approach, by:

- Clicking `v` icon adjacent to `+`, this list type of repositories to create. 
- Select `Git Repository`.
  <center><img style="border:1px solid black;" src="{{ site.baseurl }}/assets/images/easy-repository/backoffice-repository-navigation.png" alt="Easy Repository Navigation in Backoffice"/></center>
  <center><u><strong>Figure</strong> | Easy Repository Navigation in Backoffice</u></center>

- Selecting the Git Repository Opens the Wizard 
  <center><img style="border:1px solid black;" src="{{ site.baseurl }}/assets/images/easy-repository/backoffice-git-repository-wizard.png" alt="Backoffice CReate Git Repository Wizard"/></center>
  <center><u><strong>Figure </strong> | Backoffice CReate Git Repository Wizard</u></center>

- The wizard displays a form with following fields:

  <u><strong>Table</strong> | Form fields for a <strong>Git</strong> Repository </u>
  
    | Property      | Required       | Comments      |
    | ------------- | ------------- | ------------- |
    | **Code**| Yes | Git repository code - user friendly - alphanumeric|
    | **Name**| Yes | Git repository name - user friendly|
    | **Git URL**| Yes | Git repository URL starting from `https`|
    | **Git Branch** | Yes | Git repository branch, which will be cloned |
    | **Login** | No | Git repository credential, login field |
    | **Secret** | No | Git repository credential, secret field |

- Fill in the details on the form displayed on wizard.There is button with `Finish` label, that will check if GIT configuration is valid. After confirmation it will save data, otherwise shows error.



> GitHub allows to generate **Personal Access Token** to access repositories. That should be used in a way that `username` is empty and token is inserted to `secret` field.