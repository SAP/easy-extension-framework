# Easy Repository

An Easy Repository is a bundled container of many easy extensions. There can be many repository types possible, for example:
- A file system directory,
- A Git repository,
- A blob store
- An FTP directory, etc.

## Supported Repository Types
Currently, following type of repositories are supported in Easy Extension Framework:
- ***Local Repository*** - Refers to a file system directory (⚠️ Only for the development purpose)
- ***Git Repository*** - Refers to a remote Git Repository.


## Structure of the Easy Repository
The Easy Repository is the container directory at a location that has one or more easy extensions. Below are the examples of local and git easy repositories:
### Local Repository
The Easy Local repository is a directory on file system that contains multiple subdirectories inside. Each of the subdirectory represents an Easy Extension. Following figure demonstrates the structure of an Easy Local Repository at file system.

![Easy Local Repository](../../../assets/images/easy-local-repository.png)

*Figure | Easy Local Repository*

In the picture above, the directory `my-local-repository` refers to an Easy local repository. This directory contains the following subdirectories:
- demo
- easy-tutorial-step1
- easy-tutorial-step2
- easy-tutorial-step3
- easy-tutorial-step4
- easy-tutorial-step5

Each of these directories represents an Easy Extension.

### Git Repository
The Easy Git Repository is a git repository location that can be accessed remotely. A cloned version of an Easy Git Repository has the same structure as an Easy Local Repository. Each of the subpaths in the git repository represents an Easy Extension. Following figure demonstrates the structure of a Easy Git repository at GitHub.

![Easy Git Repository](../../../assets/images/easy-git-repository.png)

*Figure | Easy Git Repository*
In the snapshot above, a remote git repository is shown at GitHub and refers to an Easy Git repository. This contains the following subpaths:
- demo
- easy-tutorial-step1
- easy-tutorial-step2
- easy-tutorial-step3
- easy-tutorial-step4
- easy-tutorial-step5

Each of these subpaths represents an Easy Extension.

## Configuring an Easy Repository
An easy repository can be configured in SAP Commerce Cloud in two ways:
- [Configure via Backoffice](configuring-an-easy-repository-in-backoffice.md)
- [Configure using ImpEx Import](configuring-an-easy-repository-using-impex-import.md)

## Sample Easy Repository on Github
There is publicly available sample repository that contains sample *Easy extensions* for testing purpose [here](https://github.com/SAP-samples/easy-extension-samples).
