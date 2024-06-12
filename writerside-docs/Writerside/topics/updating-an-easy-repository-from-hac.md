# Updating the Latest Contents from the Repository

When a user configures an Easy Repository in SAP Commerce Cloud. This is just a configuration records stored in the persistent storage. The repository is not checked out locally at the server. This is the similar situation when a new pod starts of you deploy a new build on an environment at SAP Commerce Cloud.

Since the repository contains the easy extension files, this requires checking out of the easy extension code to the servers locally.

## Prerequisite
- The Easy Repository must be configured to check out locally on server. If the repository is not configured then, you see the following screen in SAP Commerce Administration Console (hAC) under Easy tab:

 <img  src="hac-no-repository-configured.png" alt="No repository configured" width="800" height="500" title="No repository configured"/>
 
 <u><strong>Figure</strong> | No repository configured</u>

- If the Easy Repository is a Git Repository then it must be secured. Please refer to the [Securing the repository configurations](securing-the-repository-configurations.md) documentation. If the repository configurations are not secured, you will get the following error on screen.

  <img  src="unsecured-repository-configuration-error.png" alt="Unsecured Repository Configuration Error" width="800" height="500" title="Unsecured Repository Configuration Error"/>

  <u><strong>Figure</strong> | Unsecured Repository Configuration Error</u>

## Updating the latest from repository in HAC
To update the repository from the remote location in SAP Commerce Administration Console (hAC), do the following:

- Login to the SAP Commerce Administration Console (hAC)
- Go to the Easy tab
  
  <img  src="hac-repository-configured-but-not-checked-out.png"  alt="Repository configured but not checked out yet" width="800" height="500" title="Repository configured but not checked out yet"/>

  <u><strong>Figure</strong> | Repository configured but not checked out yet</u>

- Click on **Update** button
- You will see the latest extensions updated on screen.

  <img  src="repository-updated-successfully.png"  alt="Repository updated successfully" width="800" height="500" title="Repository updated successfully"/>
  
  <u><strong>Figure</strong> | Repository updated successfully</u>

## Updating using the Easy Installer API
An easy repository can be updated by calling the Easy Installer API. This can either be executed synchronously or asynchronously.

### Updating Asynchronously 
<code-block lang="groovy">
easyInstaller.updateRepository('REPOSITORY_CODE')
</code-block>

or

<code-block lang="groovy">
easyInstaller.updateRepository('REPOSITORY_CODE', true)
</code-block>

### Updating Synchronously
<code-block lang="groovy">
easyInstaller.updateRepository('REPOSITORY_CODE', false)
</code-block>