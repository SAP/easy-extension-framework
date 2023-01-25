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

<img width="586" alt="Eclipse Marketplace" src="https://media.github.tools.sap/user/433/files/d6a006dc-f44e-4cd2-a116-a43bd57b82cb">

- Add `Groovy Compiler 3.0` only and confirm Selected Features

<img width="590" alt="Groovy Compiler 3.0" src="https://media.github.tools.sap/user/433/files/db0ff5f4-5872-41df-b0b0-9269a092b135">

- Review Licenses

<img width="778" alt="Review Licenses" src="https://media.github.tools.sap/user/433/files/ad9493f1-025e-467e-9239-04c0514750c2">

- Click on `Install Anyway`

<img width="599" alt="Install Anyway" src="https://media.github.tools.sap/user/433/files/5a6d8047-b07f-4f37-b310-56211ca16459">

- Click on `Restart Now`

<img width="584" alt="Restart Now" src="https://media.github.tools.sap/user/433/files/678ceb88-a9ce-4edf-babe-c6cddac92557">


## Import your Easy extension

- Go to `File` > `New` > `Groovy Project`
<img width="545" alt="Groovy Project" src="https://media.github.tools.sap/user/433/files/b7d468b9-4ab4-4eee-a716-1c3ba81abb1d">

- Uncheck `use default location` and browse to your Easy extension folder
<img width="810" alt="Use default location" src="https://media.github.tools.sap/user/433/files/76937491-07ff-44be-a892-84c6316de9bd">

- Click `Next`

<img width="810" alt="Next" src="https://media.github.tools.sap/user/433/files/bc485795-02f5-475b-b607-43f768449b42">

- Click `Projects` tab
- Select `Classpath`
- Click `Add` > `Select All` and `Ok`
<img width="819" alt="Select All" src="https://media.github.tools.sap/user/433/files/631c73a9-dc2b-4d23-a69c-09d2c3b75ce2">

- Click `Finish` and voilà! Your extension is ready for development.

<img width="276" alt="Extension is ready" src="https://media.github.tools.sap/user/433/files/6744e947-d5ad-484f-b971-d393ec5181b3">


