# IntelliJ IDEA

## Pre-requisites
Before proceeding, ensure that you have installed SAP Commerce Cloud on your local machine and have cloned the repository containing the Easy extension(s) you wish to develop.

## Install and setup SAP Commerce IntelliJ IDEA plugin

Install [SAP Commerce Developers Toolset IntelliJ IDEA plugin](https://plugins.jetbrains.com/plugin/12867-sap-commerce-developers-toolset/) and Import your SAP Commerce project in IntelliJ.

Please note it also works with the paid forked version [hybris Integration plugin for IntelliJ](https://plugins.jetbrains.com/plugin/7525-hybris-integration).

## Import your Easy extension

- Go to `File` > `Project Structure`
- Click on `+ Add` > `Import Module` and browse to your Easy extension folder
    
  <img  alt="Import Module in IntelliJ IDEA Project Structure" src="intellij-project-structure-import.png"/>
    
  <u><strong>Figure</strong> | Import Module in IntelliJ IDEA Project Structure</u>

- Select `Create module from existing source` and click `Next`

  <img  alt="Create Module from Existing Source" src="intellij-project-structure-import-wizard-1.png"/>
  
  <u><strong>Figure</strong> | Create Module from Existing Source</u>

- Groovy source directory should be automatically detected, click `Next`

  <img  alt="Imported Module from Existing Source" src="intellij-project-structure-import-wizard-2.png"/>
    
  <u><strong>Figure</strong> | Imported Module from Existing Source</u>

- Click `Next`

  <img  alt="Review Detected Libraries" src="intellij-project-structure-import-wizard-3.png"/>
    
  <u><strong>Figure</strong> | Review Detected Libraries</u>

- Click `Next`

  <img  alt="Review Suggested Module Structure" src="intellij-project-structure-import-wizard-4.png"/>
    
  <u><strong>Figure</strong> | Review Suggested Module Structure</u>

- Click `Create`

  <img  alt="Detected Frameworks" src="intellij-project-structure-import-wizard-5.png"/>
    
  <u><strong>Figure</strong> | Detected Frameworks</u>


## Configure Dependencies for Easy extension

- Go to `File` > `Project Structure`
- Select the Easy extension under `Custom`
- Click on `+ Add` > `Library...`
- Select `Platform Bootstrap` and click `Add Selected`
- Click on `Add` > `Module Dependency...`

  <img  alt="Module dependencies" src="intellij-project-structure-modules-1.png"/>
    
  <u><strong>Figure</strong> | Module dependencies</u>

- Select all modules and click `OK`

  <img  alt="Choose Modules" src="intellij-project-structure-modules-2.png"/>
    
  <u><strong>Figure</strong> | Choose Modules</u>

- Click `OK` and voilà! Your extension is ready for development.

  <img  alt="Update Module Dependencies" src="intellij-project-structure-modules.png"/>
    
  <u><strong>Figure</strong> | Update Module Dependencies</u>