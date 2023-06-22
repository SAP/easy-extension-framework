---
title: Installing an Easy Extension
---
The term ***Install*** refers to the onboarding of the code and configurations from the easy extension to your SAP Commerce Cloud runtime.

The installation of an easy extension executes the following chain of tasks:


### Deploy your Easy Extensions from HAC

The management of the deployment of extensions is done from `SAP Commerce Cloud HAC`. You can find dedicated section in menu: `Easy > Extensions`

- You need first to pull the latest version of the GIT repository
- Then you can select an extension to install

A deployment of an *Easy extension* consists on the following operations:
- Load Properties
- Load Easy Beans
- Load Easy ImpEx files
- Execute Easy Init task
- Load Easy Type System
- Load Backoffice configuration
- Update `EasyRepositoryModel` with `EasyExtensionModel` data 
- Notify cluster about change

<img src="./hac_easy_tabs.png"  width="600">


## Advanced properties

You can configure the following properties in your *local.properties* file

| Property      | Default       | Comments      |
| ------------- | ------------- | ------------- |
| **easy.applicationcontext.include.enabled**  | **true**  | By default, *Easy beans* are loaded only for  web applications indicated in **easy.applicationcontext.include.list**. By setting this property to **false**, *Easy beans*" will be loaded for all web applications during deployment. Please note, this is recommended to restrict the list of web applications to reduce the time of deployment. |
| **easy.applicationcontext.include.list**  | **/easyrest** | List all web applications separated by a coma that should load *Easy beans* (ex: */easyrest,/occ,default*) where **default** represents empty context (hac in development).  |

## IDE Setup

Here are the instructions to configure [IntelliJ](./ide_intellij_setup.md) or [Eclipse](./ide_eclipse_setup.md).
Please note, we recommend using IntelliJ that offers more capabilities.