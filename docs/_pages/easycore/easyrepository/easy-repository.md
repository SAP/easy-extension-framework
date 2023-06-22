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

## Supported Repository Types
Currently, there are following types of Easy Repositories supported in Easy Extension Framework:
- **Local Repository** (for development purpose only at developer's computer and not supported on SAP Commerce Cloud)
- **Git Repository**

On need, you can implement any other type of repsitory support. To add a new type of repository, please refer to [Adding support for additional Easy Repositoy types]({{site.baseurl}}/adding-support-for-additional-repository-types) documentation.

## Structure of the Easy Repository
The Easy Repository is the container directory at a location that has one or more easy extensions. Below are the examples of local and git easy repositories:
### Local Repository
The Easy Local repository is an directory on file system that contains multiple subdirectories inside. Each of the subdirectory represents an Easy Extension. Following figure demonstrates the structure of an Easy Local Repository at file system.
<center><img style="border:1px solid black;" src="{{ site.baseurl }}/assets/images/easy-repository/easy-local-repository.png" alt="Easy Local Repository"></center>
<center><u><strong>Figure</strong> | Easy Local Repository</u></center>

In the picture above, the directory `my-local-repository` refers to an Easy local repository. This directory contains the following subdirectorries:
- demo
- easy-tutorial-step1
- easy-tutorial-step2
- easy-tutorial-step3
- easy-tutorial-step4
- easy-tutorial-step5

Each of these directory represents an easy extension.

### Git Repository
The Easy Git Repository is a git repository location that can be accessed remotely. A cloned version of an Easy Git Repository represents the same structure as of an Easy Local Repository. Each of the subpaths in the git repository represents an Easy Extension. Following figure demonstrates the structure of a Easy Git repository at GitHub.
<center><img style="border:1px solid black;" src="{{ site.baseurl }}/assets/images/easy-repository/easy-git-repository.png" alt="Easy Git Repository"></center>
<center><u><strong>Figure</strong> | Easy Git Repository</u></center>

In the snapshot above, a remote git repository is shown at GitHub and refers to an Easy Git repository. This contains the following subpaths:
- demo
- easy-tutorial-step1
- easy-tutorial-step2
- easy-tutorial-step3
- easy-tutorial-step4
- easy-tutorial-step5

Each of these subpaths represents an easy extension.

## Configuring an Easy Repository
An easy repository can be configured in SAP Commerce Cloud in two ways:
- [Configure via Backoffice]({{site.baseurl}}{% link _pages/easycore/easyrepository/configuring-an-easy-repository-in-backoffice.md %})
- [Configure using ImpEx Import]({{site.baseurl}}{% link _pages/easycore/easyrepository/configuring-an-easy-repository-using-impex-import.md %})

## Sample Easy Repository on Github
There is publicly available sample repository that contains sample *Easy extensions* for testing purpose [here](https://github.com/SAP-samples/easy-extension-samples).