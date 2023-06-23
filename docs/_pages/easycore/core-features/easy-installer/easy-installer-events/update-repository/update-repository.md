---
title: Update Repository
---

The term ***Update of an Easy Repository*** in Easy Extension Framework refers to checkout of the latest contents from the Easy Repository to the `temp` directory of your SAP Commerce Cloud installation.

Update repository does the following internally:
1. Validate the Repository Configurations
2. Updates the latest code from the Easy Repository to SAP Commerce Cloud `Temp` directory
3. Parse Easy Extensions from Repository and Configure Easy Extension items

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

## Updating the Latest code from the Repository to SAP Commerce Cloud `Temp` directory
- ***Local Repository*** - Updating a Easy Local Repository refers to copying the latest files from the configured repository `source location` to the `temp` directory of your SAP Commerce Cloud installation.

- ***Git Repository*** - Updating a Easy Git Repository refers to executing:
    - `git clone` command for the `url` configured in the Easy Git Repository, if the repository isn't checked out yet at the `temp` direcotry of the SAP Commence Cloud server.
    - `git pull` command in the `temp` directory where the repository is already cloned and the `cloned branch` and the `configured branch` in the Easy Git Repository are `same`.
    - `git checkout` and `git pull` commands in the `temp` directory where the repository is already cloned and the `cloned branch` and the `configured branch` in the Easy Git Repository are `different`.

> Note: The repository Checkout happens at the `HYBRIS_TEMP_DIR/hybris/easy-extensions/<CODE of YOUR Easy Repository>`

## Parsing of Easy Extensions from Repository and Configuration of Easy Extension items
After updating the latest contents of the repository to temp directory, the update process parse the ***Easy Extensions*** based on the Easy Extension Manifest file i.e. `easy.json`. With the information available in the manifest, the process creates/updates easy extension item into your SAP Commerce Cloud instance.

## Updating From Administration Console
An Easy Repository is updated in the following steps from Administration console:

1. Login to Administration Console
2. Navigate to the `Easy` tab. 
    - If there are repositories configured but not updated yet, then these are visible as a Tab for each of the configured repository as displayed below:

      <center><img style="border:1px solid black;" src="{{site.baseurl}}/assets/images/easy-repository/configured-repositories-hac.png" alt="Configured Repositories with Extensions"/></center>
      <center><u><strong>Figure</strong> | Configured Repositories with Extensions</u></center>
    - If there are repositories configured and previously updated, then these are visible as a Tab for each of the configured repository as displayed below:

      <center><img style="border:1px solid black;" src="{{site.baseurl}}/assets/images/easy-repository/configured-repositories-hac-updated.png" alt="Configured Repositories"/></center>
      <center><u><strong>Figure</strong> | Configured Repositories</u></center>
    - If there are no repositories configured then thefollowing screen displays:

      <center><img style="border:1px solid black;" src="{{site.baseurl}}/assets/images/installation/validate-easy-installation.png" alt="No Repositories Configured"/></center>
      <center><u><strong>Figure</strong> | No Repositories Configured</u></center>
3. Click on the `Update` button at the bottom-left. You will see the following screen:

      <center><img style="border:1px solid black;" src="{{site.baseurl}}/assets/images/easy-repository/configured-repositories-hac-updated-with-message.png" alt="Configured Repositories with Extensions and Message"/></center>
      <center><u><strong>Figure</strong> | Configured Repositories with Extensions and Message</u></center>
4. The screen shows the easy extensions updated.

## Other Options
