# IntelliJ Setup for Easy extension development

## Overview

This page aims to guide you through the process of configuring the IntelliJ IDE for developing an Easy extension. By using IntelliJ, you will have access to Groovy code checks, autocompletion, including SAP Commmerce API, and debugging capabilities.

## Pre-requisites
Before proceeding, ensure that you have installed SAP Commerce Cloud on your local machine and have cloned the repository containing the Easy extension(s) you wish to develop.

## Install and setup [y] hybris Integration plugin for IntelliJ

Install the ([y] hybris Integration plugin for IntelliJ)[https://plugins.jetbrains.com/plugin/7525-hybris-integration] and import your SAP Commerce project in IntelliJ.
Watch the video here: https://www.youtube.com/watch?v=SnwyiUICx8I

## Import your Easy extension

- Go to `File` > `Project Structure`
- Click on `Add` > `Import Module` and browse to your Easy extension folder

<img width="500" alt="intellij_project_structure_import Marketplace" src="img/intellij_project_structure_import">

- Select `Create module from existing source` and click `Next`

<img width="500" alt="intellij_project_structure_import_wizard_1 Marketplace" src="img/intellij_project_structure_import_wizard_1">

- Groovy source directory should be automatically detected, click `Next`

<img width="500" alt="intellij_project_structure_import_wizard_2 Marketplace" src="img/intellij_project_structure_import_wizard_2">

- Click `Next`

<img width="500" alt="intellij_project_structure_import_wizard_3 Marketplace" src="img/intellij_project_structure_import_wizard_3">

- Click `Next`

<img width="500" alt="intellij_project_structure_import_wizard_4 Marketplace" src="img/intellij_project_structure_import_wizard_4">

- Click `Create`

<img width="500" alt="intellij_project_structure_import_wizard_5 Marketplace" src="img/intellij_project_structure_import_wizard_5">


## Configure Easy extension

- Go to `File` > `Project Structure`
- Select the Easy extension under `Custom`
- Click on `Add` > `Library...`
- Select `Platform Bootstrap` and click `Add Selected`
- Click on `Add` > `Module Dependency...`

<img width="500" alt="intellij_project_structure_modules_1 Marketplace" src="img/intellij_project_structure_modules_1">

- Select all modules and click `OK`

<img width="500" alt="intellij_project_structure_modules_2 Marketplace" src="img/intellij_project_structure_modules_2">

- Click `OK` and voilà! Your extension is ready for development.

<img width="500" alt="intellij_project_structure_modules Marketplace" src="img/intellij_project_structure_modules">
