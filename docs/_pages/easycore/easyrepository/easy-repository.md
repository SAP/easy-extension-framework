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
### Local Repository
<center><img src="{{ site.baseurl }}/assets/images/easy-repository/easy-local-repository.png" alt="Easy Local Repository"></center>
<center><u>Figure | Easy Local Repository</u></center>

### Git Repository
<center><img src="{{ site.baseurl }}/assets/images/easy-repository/easy-git-repository.png" alt="Easy Git Repository"></center>
<center><u>Figure | Easy Git Repository</u></center>


## Configuring an Easy Repository
An easy repository can be configured in SAP Commerce Cloud in two ways:
- [Configure via Backoffice]({{site.baseurl}}{% link _pages/easycore/easyrepository/configuring-an-easy-repository-in-backoffice.md %})
- [Configure using ImpEx Import]({{site.baseurl}}{% link _pages/easycore/easyrepository/configuring-an-easy-repository-using-impex-import.md %})

## Sample Easy Repository on Github
There is publicly available sample repository that contains sample *Easy extensions* for testing purpose [here](https://github.com/SAP-samples/easy-extension-samples).