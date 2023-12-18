# Eclipse

***

## Pre-requisites
Before proceeding, ensure that you have installed SAP Commerce Cloud on your local machine and have cloned the repository containing the Easy extension(s) you wish to develop.

## Install SAP Hybris Commerce Development Tools for Eclipse

Install the Eclipse Plugin for SAP Commerce and set up your workspace for your local SAP Commerce installation.
See the documentation here: https://github.com/SAP/hybris-commerce-eclipse-plugin

## Install Groovy Development Tools from Eclipse Marketplace

- Go to `Help` > `Eclipse Marketplace...`
- Search for Groovy and install `Groovy Development Tools`

  <img alt="Eclipse Marketplace" src="eclipse-marketplace.png"/>

  <u><strong>Figure</strong> | Eclipse Marketplace</u>

- Add `Groovy Compiler 3.0` only and confirm Selected Features

  <img alt="Groovy Compiler 3.0" src="confirm-selected-features.png"/>

  <u><strong>Figure</strong> | Select Groovy Compiler 3.0</u>

- Review Licenses

  <img alt="Review Licenses" src="review-licenses.png"/>

  <u><strong>Figure</strong> | Review Licenses</u>

- Click on `Install Anyway`

  <img alt="Install Anyway" src="security-warning.png"/>

  <u><strong>Figure</strong> | Install Anyway</u>

- Click on `Restart Now`

  <img alt="Restart Now" src="eclipse-restart.png"/>

  <u><strong>Figure</strong> | Restart Now</u>


## Import your Easy extension

- Go to `File` > `New` > `Groovy Project`

  <img alt="Groovy Project" src="groovy-project-menu.png"/>

  <u><strong>Figure</strong> | Groovy Project Menu</u>

- Uncheck `use default location` and browse to your Easy extension folder
  
  <img alt="Use default location" src="groovy-project-wizard-1.png"/>

  <u><strong>Figure</strong> | Uncheck `Use default location`</u>

- Click `Next`

  <img alt="Next" src="groovy-project-wizard-2.png"/>

  <u><strong>Figure</strong> | Click on Next</u>

- Click `Projects` tab
- Select `Classpath`
- Click `Add` > `Select All` and `Ok`
  
  <img alt="Select All" src="groovy-project-wizard-3.png"/>

  <u><strong>Figure</strong> | Select All</u>

- Click `Finish` and voilà! Your extension is ready for development.

  <img alt="Extension is ready" src="groovy-project-wizard-4.png"/>

  <u><strong>Figure</strong> | Extension is ready</u>