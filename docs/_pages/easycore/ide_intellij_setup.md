# IntelliJ Setup for Easy extension development

## Overview

This page aims to guide you through the process of configuring the IntelliJ IDE for developing an Easy extension. By using IntelliJ, you will have access to Groovy code checks, autocompletion, including SAP Commmerce API, and debugging capabilities.

## Pre-requisites
Before proceeding, ensure that you have installed SAP Commerce Cloud on your local machine and have cloned the repository containing the Easy extension(s) you wish to develop.

## Install and setup SAP Commerce IntelliJ IDEA plugin

Install [SAP Commerce Developers Toolset IntelliJ IDEA plugin](https://plugins.jetbrains.com/plugin/12867-sap-commerce-developers-toolset/) and Import your SAP Commerce project in IntelliJ.

Please note it also works with the paid forked version [hybris Integration plugin for IntelliJ](https://plugins.jetbrains.com/plugin/7525-hybris-integration).

## Import your Easy extension

- Go to `File` > `Project Structure`
- Click on `+ Add` > `Import Module` and browse to your Easy extension folder

<img width="500" alt="intellij_project_structure_import" src="img/intellij_project_structure_import.png">

- Select `Create module from existing source` and click `Next`

<img width="500" alt="intellij_project_structure_import_wizard_1" src="img/intellij_project_structure_import_wizard_1.png">

- Groovy source directory should be automatically detected, click `Next`

<img width="500" alt="intellij_project_structure_import_wizard_2" src="img/intellij_project_structure_import_wizard_2.png">

- Click `Next`

<img width="500" alt="intellij_project_structure_import_wizard_3" src="img/intellij_project_structure_import_wizard_3.png">

- Click `Next`

<img width="500" alt="intellij_project_structure_import_wizard_4" src="img/intellij_project_structure_import_wizard_4.png">

- Click `Create`

<img width="500" alt="intellij_project_structure_import_wizard_5" src="img/intellij_project_structure_import_wizard_5.png">


## Configure Easy extension

- Go to `File` > `Project Structure`
- Select the Easy extension under `Custom`
- Click on `+ Add` > `Library...`
- Select `Platform Bootstrap` and click `Add Selected`
- Click on `Add` > `Module Dependency...`

<img width="500" alt="intellij_project_structure_modules_1" src="img/intellij_project_structure_modules_1.png">

- Select all modules and click `OK`

<img width="500" alt="intellij_project_structure_modules_2" src="img/intellij_project_structure_modules_2.png">

- Click `OK` and voilà! Your extension is ready for development.

<img width="500" alt="intellij_project_structure_modules" src="img/intellij_project_structure_modules.png">
