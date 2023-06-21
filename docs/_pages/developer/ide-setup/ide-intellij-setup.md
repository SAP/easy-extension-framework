---
title: IntelliJ Setup for Easy extension development
---

This page aims to guide you through the process of configuring the IntelliJ IDE for developing an Easy extension. By using IntelliJ, you will have access to Groovy code checks, autocompletion, including SAP Commmerce API, and debugging capabilities.

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

## Pre-requisites
Before proceeding, ensure that you have installed SAP Commerce Cloud on your local machine and have cloned the repository containing the Easy extension(s) you wish to develop.

## Install and setup SAP Commerce IntelliJ IDEA plugin

Install [SAP Commerce Developers Toolset IntelliJ IDEA plugin](https://plugins.jetbrains.com/plugin/12867-sap-commerce-developers-toolset/) and Import your SAP Commerce project in IntelliJ.

Please note it also works with the paid forked version [hybris Integration plugin for IntelliJ](https://plugins.jetbrains.com/plugin/7525-hybris-integration).

## Import your Easy extension

- Go to `File` > `Project Structure`
- Click on `+ Add` > `Import Module` and browse to your Easy extension folder

    <center><img style="border:1px solid black;" width="500" alt="Import Module in IntelliJ IDEA Project Structure" src="{{site.baseurl}}/assets/images/developer/ide-setup/intellij-project-structure-import.png"/>
    <center><u<strong>Figure</strong> | Import Module in IntelliJ IDEA Project Structure</u></center>

- Select `Create module from existing source` and click `Next`

    <center><img style="border:1px solid black;" width="500" alt="Create Module from Existing Source" src="{{site.baseurl}}/assets/images/developer/ide-setup/intellij-project-structure-import-wizard-1.png"/></center>
    <center><u<strong>Figure</strong> | Create Module from Existing Source</u></center>

- Groovy source directory should be automatically detected, click `Next`

    <center><img style="border:1px solid black;" width="500" alt="Imported Module from Existing Source" src="{{site.baseurl}}/assets/images/developer/ide-setup/intellij-project-structure-import-wizard-2.png"/></center>
    <center><u<strong>Figure</strong> | Imported Module from Existing Source</u></center>

- Click `Next`

    <center><img style="border:1px solid black;" width="500" alt="Review Detected Libraries" src="{{site.baseurl}}/assets/images/developer/ide-setup/intellij-project-structure-import-wizard-3.png"/></center>
    <center><u<strong>Figure</strong> | Review Detected Libraries</u></center>

- Click `Next`

    <center><img style="border:1px solid black;" width="500" alt="Review Suggested Module Structure" src="{{site.baseurl}}/assets/images/developer/ide-setup/intellij-project-structure-import-wizard-4.png"/></center>
    <center><u<strong>Figure</strong> | Review Suggested Module Structure</u></center>

- Click `Create`

    <center><img style="border:1px solid black;" width="500" alt="Detected Frameworks" src="{{site.baseurl}}/assets/images/developer/ide-setup/intellij-project-structure-import-wizard-5.png"/></center>
    <center><u<strong>Figure</strong> | Detected Frameworks</u></center>


## Configure Dependencies for Easy extension

- Go to `File` > `Project Structure`
- Select the Easy extension under `Custom`
- Click on `+ Add` > `Library...`
- Select `Platform Bootstrap` and click `Add Selected`
- Click on `Add` > `Module Dependency...`

   <center><img style="border:1px solid black;" width="500" alt="Module dependencies" src="{{site.baseurl}}/assets/images/developer/ide-setup/intellij-project-structure-modules-1.png"/></center>
    <center><u<strong>Figure</strong> | Module dependencies</u></center>

- Select all modules and click `OK`

   <center><img style="border:1px solid black;" width="500" alt="Choose Modules" src="{{site.baseurl}}/assets/images/developer/ide-setup/intellij-project-structure-modules-2.png"/></center>
    <center><u<strong>Figure</strong> | Choose Modules</u></center>

- Click `OK` and voila! Your extension is ready for development.

   <center><img style="border:1px solid black;" width="500" alt="Update Module Dependencies" src="{{site.baseurl}}/assets/images/developer/ide-setup/intellij-project-structure-modules.png"/></center>
    <center><u<strong>Figure</strong> | Update Module Dependencies</u></center>
