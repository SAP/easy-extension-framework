# Easy Core

## Overview
This repo contains the core features of *Easy* extensibility framework, the new extensibility suite for SAP Commerce Cloud.
The objective of *Easy* is to reduce the time to value of SAP Commerce Cloud project by improving development productivity and developer experience.

With *Easy*, you can implement your customizations as *Easy Extensions* and deploy them at runtime on SAP Commerce Cloud from your Git repository.

## Installation

### Prerequisites
- SAP Commerce 22.11

### Install Easy Extensibility Framework extensions

1. Download [Easy Extensibility Framework extensions](https://github.tools.sap/cx-boosters/easy-extensibility-framework)
2. Add Easy core extensions to your `localextensions.xml` file:
```localextensions.xml
    <extension dir="easycore" />
    <extension dir="easytype" />    
    <extension dir="easybackoffice" />    
    <extension dir="easyrest" /> 
```
3. Run `ant clean all`
4. `ant initialize -Dtenant=master`
5. Start SAP Commerce Cloud server `<HYBRIS_HOME>/bin/platform/hybrisserver.sh`

### Setup your Easy Repository with Backoffice

Easy Repositories can be configured from `SAP Commerce Backoffice` application or by ImpEx. You can find dedicated section in Navigation Pane: `Easy > Easy Core > Repositories`

<img src="./bo_nav.png"  width="600">

Here you can find list of all configured repositories. To add new one, use standard Backoffice approach, by clicking `+` icon, which opens wizard for Repository creation.

<img src="./bo_repo_wizard.png"  width="600">

There is button `Validate`, which will check if GIT configuration is valid. After confirmation it will save data, otherwise shows error.

| Property      | Info       | Comments      |
| ------------- | ------------- | ------------- |
| **Code**| (Required) | Git repository code - user friendly|
| **Name**| (Required) | Git repository name - user friendly|
| **Git URL**| (Required) | Git repository URL starting from `https`|
| **Git Branch** | default=main | Git repository branch, which will be cloned |
| **Login** | (empty) | Git repository credential, login field |
| **Secret** | (empty) | Git repository credential, secret field |

There is publicly available sample repository that contains sample *Easy extensions* for testing purpose here: https://github.tools.sap/cx-boosters/easy-extension-samples

> GitHub allows to generate **Personal Access Token** to access repositories. That should be used in a way that `username` is empty and token is inserted to `secret` field.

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
- Update `RepositoryModel` with `EasyExtensionModel` data 
- Notify cluster about change

<img src="./hac_easy_tabs.png"  width="600">

**Developer tip**

During the development of an Easy extension, you may not want to execute all these operations but maybe only the one that are required so it accelerates the deployment.
Below is a Groovy script that pulls the repository and reloads beans only for *helloworld* extension:
```Groovy
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;

repoCode = "easy-extension-samples";
extensionId = "helloworld";
user = userService.getCurrentUser().getUid();
globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
parameters = EasyExtensionActionParameters.instance().withInitImpexEnabled(false).withInitScriptEnabled(false).withInitPropertiesEnabled(false).withLoadBeansEnabled(true).withGlobalEventId(globalDeploymentId).withUserId(user);

easyRepositoryService.updateRepository(repoCode);
easyExtensionService.uninstallExtension(repoCode, extensionId, parameters);
```

## Easy extension

Below is the structure expected for an *Easy extension*:

<img src="./easy_extension_structure.png"  width="600">

### 1 - Easy extension definition file

**easy.json** is the definiton file of the *Easy extension*, it contains the information below.

| Property      | Mandatory       | Default       | Comments      |
| ------------- | ------------- | ------------- | ------------- |
| **id** | Yes | No value | The id of the *Easy extension*. It should not contain any special character |
| **name** | Yes | No value | The name of the *Easy extension* |
| **version** | Yes | No value | The version of the *Easy extension* |
| **icon** | Yes | No value | The url of the icon of the *Easy extension* |
| **groovy_main_path** | No | The root folder of the extension | The folder where is localed the Groovy code for execution |
| **groovy_test_path** | No | The root folder of the extension | The folder where is localed the Groovy files for testing |
| **Init** | No | **Init.groovy** | The name of the Groovy script to execute each time the extension is deployed |

Below is an example:
```
{
    "id" : "helloworld",
    "name" : "Hello World",
    "version" :  "0.0.1",
    "icon" : "https://cdn.iconscout.com/icon/premium/png-512-thumb/hello-world-3885454-3226925.png",    
    "groovy_main_path" :  "src/main/groovy",
    "groovy_test_path" :  "src/test/groovy",    
    "init" : "Init.groovy"
}
```

### 2 - Easy property file
In **easy.properties**, you indicate the SAP Commerce Cloud properties you want to configure. Once these properties are defined, they are available in the platform as any other properties called by **ConfigurationService**.

### 3 - Groovy folders
The Groovy folders is where are located the Groovy code of the extension. By default, the Groovy code is expected at the root of the extension. This path can be changed in the *Easy extension definition file*.

### 4 - Easy beans
In **EasyBeans.groovy**, you indicate the *Easy beans* you want to configure. Once these Easy beans are defined, they are available in SAP Commerce Cloud platform as  any other Spring beans.  

In the example below, we create **greeterService** and override **priceService**.

```groovy
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader

LOG = LoggerFactory.getLogger("helloworld");
LOG.debug('Register Spring beans');

def reader = new GroovyBeanDefinitionReader(spring.getBeanFactory())

reader.beans {
    greeterService(service.GreeterService) {
        configurationService = spring.getBean("configurationService")
    }
    priceService(service.EasyPriceService) {
    }
}
```

### 5 - Easy ImpEx
**easy.impex** contains the ImpEx lines that will be imported each time the *Easy extension* is deployed.

### 6 - Easy Init script
The *Easy Init script* is executed at the deploymement of the extension. By default, the name of the script is **Init.groovy** and it is expected at the root of Groovy main folder. The name can be changed in the *Easy extension definition file*.

### 7 - Easy Type System
See [Easy Type](/docs/easytype/README.md)

### 8 - Easy Backoffice
See [Easy Backoffice](/docs/easybackoffice/README.md)

## Advanced properties

You can configure the following properties in your *local.properties* file

| Property      | Default       | Comments      |
| ------------- | ------------- | ------------- |
| **easy.loadextensions.startup.enabled** | **true**  |  If **false**, *Easy extensions* will not be deployed at startup |
| **easy.loadextensions.parrallelism**  | Number of processors of the machine | Indicate the number of threads the server will use to deploy *Easy extensions* |
| **easy.applicationcontext.include.enabled**  | **true**  | By default, *Easy beans* are loaded only for  web applications indicated in **easy.applicationcontext.include.list**. By setting this property to **false**, *Easy beans*" will be loaded for all web applications during deployment. Please note, this is recommended to restrict the list of web applications to reduce the time of deployment. |
| **easy.applicationcontext.include.list**  | **/easyrest** | List all web applications separated by a coma that should load *Easy beans* (ex: */easyrest,/occ,default*) where **default** represents empty context (hac in development).  |

## HAC Development

For detailed information about development and extension solution, please read [HAC Developer Guide](./hac_developer_guide.md).

# License
Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved. This project is licensed under the Apache Software License, version 2.0 except as noted otherwise in the [LICENSE file](LICENSES/Apache-2.0.txt).
