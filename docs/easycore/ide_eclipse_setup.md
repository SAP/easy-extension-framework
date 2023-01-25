# Eclipse Setup for Easy extension development

## Overview

This page aims to guide you through the process of configuring the Eclipse IDE for developing an Easy extension. By using Eclipse, you will have access to Groovy code checks and autocompletion, including SAP Commmerce API.

## Pre-requisites
Before proceeding, ensure that you have installed SAP Commerce Cloud on your local machine and have cloned the repository containing the Easy extension(s) you wish to develop.

## Install SAP Hybris Commerce Development Tools for Eclipse

Install the Eclipse Plugin for SAP Commerce and setup your workspae for your local SAP Commerce installation.
See the documentation here: https://github.com/SAP/hybris-commerce-eclipse-plugin

## Install Groovy Development Tools from Eclipse Marketplace

- Go to `Help` > `Eclipse Marketplace...`
- Search for Groovy and install `Groovy Development Tools`

<img width="586" alt="Eclipse Marketplace" src="img/eclipse_marketplace.png">

- Add `Groovy Compiler 3.0` only and confirm Selected Features

<img width="590" alt="Groovy Compiler 3.0" src="img/confirm_selected_features.png">

- Review Licenses

<img width="778" alt="Review Licenses" src="img/review_licenses.png">

- Click on `Install Anyway`

<img width="599" alt="Install Anyway" src="img/security_warning.png">

- Click on `Restart Now`

<img width="584" alt="Restart Now" src="img/eclipse_restart.png">


## Import your Easy extension

- Go to `File` > `New` > `Groovy Project`
<img width="545" alt="Groovy Project" src="img/groovy_project_menu.png">

- Uncheck `use default location` and browse to your Easy extension folder
<img width="810" alt="Use default location" src="img/groovy_project_wizard_1.png">

- Click `Next`

<img width="810" alt="Next" src="img/groovy_project_wizard_2.png">

- Click `Projects` tab
- Select `Classpath`
- Click `Add` > `Select All` and `Ok`
<img width="819" alt="Select All" src="img/groovy_project_wizard_3.png">

- Click `Finish` and voilà! Your extension is ready for development.

<img width="276" alt="Extension is ready" src="img/groovy_project_wizard_4.png">


