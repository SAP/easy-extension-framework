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

![intellij_project_structure_import](img/intellij_project_structure_import.png)

- Select `Create module from existing source` and click `Next`

![intellij_project_structure_import_wizard_1](img/intellij_project_structure_import_wizard_1.png)

- Groovy source directory should be automatically detected, click `Next`

![intellij_project_structure_import_wizard_2](img/intellij_project_structure_import_wizard_2.png)

- Click `Next`

![intellij_project_structure_import_wizard_3](img/intellij_project_structure_import_wizard_3.png)

- Click `Next`

![intellij_project_structure_import_wizard_4](img/intellij_project_structure_import_wizard_4.png)

- Click `Create`

![intellij_project_structure_import_wizard_5](img/intellij_project_structure_import_wizard_5.png)


## Configure Easy extension

- Go to `File` > `Project Structure`
- Select the Easy extension under `Custom`
- Click on `Add` > `Library...`
- Select `Platform Bootstrap` and click `Add Selected`
- Click on `Add` > `Module Dependency...`

![intellij_project_structure_modules_1](img/intellij_project_structure_modules_1.png)

- Select all modules and click `OK`

![intellij_project_structure_modules_2](img/intellij_project_structure_modules_2.png)

- Click `OK` and voilà! Your extension is ready for development.

![img/intellij_project_structure_modules](img/intellij_project_structure_modules.png)
