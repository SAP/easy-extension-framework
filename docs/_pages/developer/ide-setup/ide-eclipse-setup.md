---
title: Eclipse Setup for Easy extension development
---

This page aims to guide you through the process of configuring the Eclipse IDE for developing an Easy extension. By using Eclipse, you will have access to Groovy code checks and autocompletion, including SAP Commmerce API.

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

## Pre-requisites
Before proceeding, ensure that you have installed SAP Commerce Cloud on your local machine and have cloned the repository containing the Easy extension(s) you wish to develop.

## Install SAP Hybris Commerce Development Tools for Eclipse

Install the Eclipse Plugin for SAP Commerce and setup your workspae for your local SAP Commerce installation.
See the documentation here: https://github.com/SAP/hybris-commerce-eclipse-plugin

## Install Groovy Development Tools from Eclipse Marketplace

- Go to `Help` > `Eclipse Marketplace...`
- Search for Groovy and install `Groovy Development Tools`

  <center><img style="border:1px solid black;" alt="Eclipse Marketplace" src="{{site.baseurl}}/assets/images/developer/ide-setup/eclipse-marketplace.png"/>

  <center><u><strong>Figure</strong> | Eclipse Marketplace</u></center>

- Add `Groovy Compiler 3.0` only and confirm Selected Features

  <center><img style="border:1px solid black;" alt="Groovy Compiler 3.0" src="{{site.baseurl}}/assets/images/developer/ide-setup/confirm-selected-features.png"/>

  <center><u><strong>Figure</strong> | Select Groovy Compiler 3.0</u></center>

- Review Licenses

  <center><img style="border:1px solid black;" alt="Review Licenses" src="{{site.baseurl}}/assets/images/developer/ide-setup/review-licenses.png"/>

  <center><u><strong>Figure</strong> | Review Licenses</u></center>

- Click on `Install Anyway`

  <center><img style="border:1px solid black;" alt="Install Anyway" src="{{site.baseurl}}/assets/images/developer/ide-setup/security-warning.png"/>

  <center><u><strong>Figure</strong> | Install Anyway</u></center>

- Click on `Restart Now`

  <center><img style="border:1px solid black;" alt="Restart Now" src="{{site.baseurl}}/assets/images/developer/ide-setup/eclipse-restart.png"/>

  <center><u><strong>Figure</strong> | Restart Now</u></center>


## Import your Easy extension

- Go to `File` > `New` > `Groovy Project`
  <center><img style="border:1px solid black;" alt="Groovy Project" src="{{site.baseurl}}/assets/images/developer/ide-setup/groovy-project-menu.png"/>

  <center><u><strong>Figure</strong> | Groovy Project Menu</u></center>

- Uncheck `use default location` and browse to your Easy extension folder
  <center><img style="border:1px solid black;" alt="Use default location" src="{{site.baseurl}}/assets/images/developer/ide-setup/groovy-project-wizard_1.png"/>

  <center><u><strong>Figure</strong> | Uncheck `Use default location`</u></center>

- Click `Next`

  <center><img style="border:1px solid black;" alt="Next" src="{{site.baseurl}}/assets/images/developer/ide-setup/groovy-project-wizard-2.png"/>

  <center><u><strong>Figure</strong> | Click on Next</u></center>

- Click `Projects` tab
- Select `Classpath`
- Click `Add` > `Select All` and `Ok`
  <center><img style="border:1px solid black;" alt="Select All" src="{{site.baseurl}}/assets/images/developer/ide-setup/groovy-project-wizard-3.png"/>

  <center><u><strong>Figure</strong> | Select All</u></center>

- Click `Finish` and voila! Your extension is ready for development.

  <center><img style="border:1px solid black;" alt="Extension is ready" src="{{site.baseurl}}/assets/images/developer/ide-setup/groovy-project-wizard-4.png"/>

  <center><u><strong>Figure</strong> | Extension is ready</u></center>


