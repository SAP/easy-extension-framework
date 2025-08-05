# IntelliJ IDEA Setup Guide

## Prerequisites
Before you begin, ensure that SAP Commerce Cloud is installed on your local machine and that you have cloned the repository containing the Easy extension(s) you intend to develop.

## Install and Configure the SAP Commerce IntelliJ IDEA Plugin

Install the [SAP Commerce Developers Toolset IntelliJ IDEA plugin](https://plugins.jetbrains.com/plugin/12867-sap-commerce-developers-toolset/) and import your SAP Commerce project into IntelliJ IDEA.

> Note: The plugin is also compatible with the paid fork, [Hybris Integration plugin for IntelliJ](https://plugins.jetbrains.com/plugin/7525-hybris-integration).

## Import Your Easy Extension

1. Navigate to `File` > `Project Structure`.
2. Click `+ Add` > `Import Module` and browse to your Easy extension folder.

   <img alt="Import Module in IntelliJ IDEA Project Structure" src="intellij-project-structure-import.png"/>

   <u><strong>Figure</strong> | Import Module in IntelliJ IDEA Project Structure</u>

3. Select `Create module from existing source` and click `Next`.

   <img alt="Create Module from Existing Source" src="intellij-project-structure-import-wizard-1.png"/>

   <u><strong>Figure</strong> | Create Module from Existing Source</u>

4. Ensure the Groovy source directory is automatically detected, then click `Next`.

   <img alt="Imported Module from Existing Source" src="intellij-project-structure-import-wizard-2.png"/>

   <u><strong>Figure</strong> | Imported Module from Existing Source</u>

5. Click `Next`.

   <img alt="Review Detected Libraries" src="intellij-project-structure-import-wizard-3.png"/>

   <u><strong>Figure</strong> | Review Detected Libraries</u>

6. Click `Next`.

   <img alt="Review Suggested Module Structure" src="intellij-project-structure-import-wizard-4.png"/>

   <u><strong>Figure</strong> | Review Suggested Module Structure</u>

7. Click `Create`.

   <img alt="Detected Frameworks" src="intellij-project-structure-import-wizard-5.png"/>

   <u><strong>Figure</strong> | Detected Frameworks</u>

## Configure Dependencies for the Easy Extension

1. Go to `File` > `Project Structure`.
2. Select the Easy extension under `Custom`.
3. Click `+ Add` > `Library...`.
4. Select `Platform Bootstrap` and click `Add Selected`.
5. Click `Add` > `Module Dependency...`.

   <img alt="Module dependencies" src="intellij-project-structure-modules-1.png"/>

   <u><strong>Figure</strong> | Module dependencies</u>

6. Select all required modules and click `OK`.

   <img alt="Choose Modules" src="intellij-project-structure-modules-2.png"/>

   <u><strong>Figure</strong> | Choose Modules</u>

7. Click `OK` to complete the setup. Your extension is now ready for development.

   <img alt="Update Module Dependencies" src="intellij-project-structure-modules.png"/>

   <u><strong>Figure</strong> | Update Module Dependencies</u>