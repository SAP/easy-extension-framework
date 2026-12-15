# IntelliJ IDEA Setup Guide

## Prerequisites
Before you begin, ensure that SAP Commerce Cloud is installed on your local machine and that you have cloned the repository containing the Easy extension(s) you intend to develop.

## Install and Configure the SAP Commerce IntelliJ IDEA Plugin

Install the [SAP Commerce Developers Toolset IntelliJ IDEA plugin](https://plugins.jetbrains.com/plugin/12867-sap-commerce-developers-toolset/) and import your SAP Commerce project into IntelliJ IDEA.

!!! note
    The plugin is also compatible with the paid fork, [Hybris Integration plugin for IntelliJ](https://plugins.jetbrains.com/plugin/7525-hybris-integration).

## Import Your Easy Extension

1. Navigate to `File` > `Project Structure`.
2. Click `+ Add` > `Import Module` and browse to your Easy extension folder.

   ![Import Module in IntelliJ IDEA Project Structure](../../../assets/images/intellij-project-structure-import.png)

   *Figure | Import Module in IntelliJ IDEA Project Structure*

3. Select `Create module from existing source` and click `Next`.

   ![Create Module from Existing Source](../../../assets/images/intellij-project-structure-import-wizard-1.png)

   *Figure | Create Module from Existing Source*

4. Ensure the Groovy source directory is automatically detected, then click `Next`.

   ![Imported Module from Existing Source](../../../assets/images/intellij-project-structure-import-wizard-2.png)

   *Figure | Imported Module from Existing Source*

5. Click `Next`.

   ![Review Detected Libraries](../../../assets/images/intellij-project-structure-import-wizard-3.png)

   *Figure | Review Detected Libraries*

6. Click `Next`.

   ![Review Suggested Module Structure](../../../assets/images/intellij-project-structure-import-wizard-4.png)

   *Figure | Review Suggested Module Structure*

7. Click `Create`.

   ![Detected Frameworks](../../../assets/images/intellij-project-structure-import-wizard-5.png)

   *Figure | Detected Frameworks*

## Configure Dependencies for the Easy Extension

1. Go to `File` > `Project Structure`.
2. Select the Easy extension under `Custom`.
3. Click `+ Add` > `Library...`.
4. Select `Platform Bootstrap` and click `Add Selected`.
5. Click `Add` > `Module Dependency...`.

   ![Module dependencies](../../../assets/images/intellij-project-structure-modules-1.png)

   *Figure | Module dependencies*

6. Select all required modules and click `OK`.

   ![Choose Modules](../../../assets/images/intellij-project-structure-modules-2.png)

   *Figure | Choose Modules*

7. Click `OK` to complete the setup. Your extension is now ready for development.

   ![Update Module Dependencies](../../../assets/images/intellij-project-structure-modules.png)

   *Figure | Update Module Dependencies*
