# Easy Core

## Overview
This repo contains the core features of *Easy* extensibility framework, the new extensibility suite for SAP Commerce Cloud.
The objective of *Easy* is to reduce the time to value of SAP Commerce Cloud project by improving development productivity and developer experience.

With *Easy*, you can implement your customizations as *Easy Extensions* and deploy them at runtime on SAP Commerce Cloud from your Git repository. 

## How to configure

To configure your repo, add the following properties in your *local.properties* file

```properties
# git repository URL
easy.repository.url=
# git repository branch
easy.repository.branch=
# git authorization login
easy.repository.login=
# git authorization secret/token
easy.repository.secret=
# flag if secret should be stored in-memory configuration map. By default it is false. 
# ATTENTION: then secret can be exposed through listing configuration in hac/groovy
easy.repository.secret.store=false
```

Here is an example of repo that contains pre-built *Easy extensions* for SAP Commerce Cloud that you can use for testing purpose: 
```properties
easy.repository.url=https://github.com/YannickRobin/easy_extensions_demo
easy.repository.branch=
```

Check the _Hello World_ extension here: https://github.com/YannickRobin/easy_extensions_demo/tree/main/helloworld

| Property      | Default       | Comments      |
| ------------- | ------------- | ------------- |
| **easy.repository.url**| (empty) | Git repository URL starting from `https`|
| **easy.repository.branch** | main | Git repository branch, which will be cloned |
| **easy.repository.login** | (empty) | Git repository credential, login field |
| **easy.repository.secret** | (empty) | Git repository credential, secret field |
| **easy.repository.secret.store**| false | Security flag, which by default set to `false` and doesn't allow to store password in project configuration, and it will not allow to sniff password from e.g. groovy scripts | 

## Git repository configuration

Git configuration form contains 3 fields:
 - **checkbox**: Add user/secret authentication
 - **input field**: Username
 - **input password field**: Secret

To enable user/secret configuration it is required to enable checkbox, set up user credentials fields and click **Validate** to check if configuration is correct.

If configuration is correct, it is required to click **Update Configuration** to propagate settings to nodes in cluster.

> GitHub allows to generate **Personal Access Token** to access repositories. That should be used in a way that `username` is empty and token is inserted to `secret` field.


## How to deploy

A deployment of an *Easy extension* consists on the following operations:
- Pulling extensions from the repository
- Loading each extensions
    - Initialising properties
    - Loading properties
    - Loading *Easy beans*
    - Running initialization script
    - Loading ImpEx file

To deploy *Easy extensions*:
- Connect to HAC
- Go to *Easy* > *Extensions*
- Click *Redeploy Extensions*

<img src="docs/hac_easy_2.png"  width="600">

## Easy extension

Below is the structure expected for an *Easy extension*:

<img src="docs/easy_extension_structure.png"  width="600">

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

### 5 - Easy Init script
The *Easy Init script* is executed at the deploymement of the extension. By default, the name of the script is **Init.groovy** and it is expected at the root of Groovy main folder. The name can be changed in the *Easy extension definition file*.

### 6 - Easy ImpEx
**easy.impex** contains the ImpEx lines that will be imported each time the *Easy extension* is deployed. 

## Advanced properties

You can configure the following properties in your *local.properties* file

| Property      | Default       | Comments      |
| ------------- | ------------- | ------------- |
| **easy.loadextensions.startup.enabled** | **true**  |  If **false**, *Easy extensions* will not be deployed at startup |
| **easy.loadextensions.parrallelism**  | Number of processors of the machine | Indicate the number of threads the server will use to deploy *Easy extensions* |
| **easy.applicationcontext.include.enabled**  | **true**  | By default, *Easy beans* are loaded only for  web applications indicated in **easy.applicationcontext.include.list**. By setting this property to **false**, *Easy beans*" will be loaded for all web applications during deployment. Please note, this is recommended to restrict the list of web applications to reduce the time of deployment. |
| **easy.applicationcontext.include.list**  | **/easyrest** | List all web applications separated by a coma that should load *Easy beans* (ex: */easyrest,/easyreport*).  |

## Development

### Pre-requisites

If you use tanuki-wrapper in project, system should automatically reload tomcat after build, so no need to do any changes.
Personally due to Mac M1 I cut-out tanuki and using vanilla tomcat. To allow default Tomcat reloading it is required to modify context, which is in hybris auto-generated. It is possible to customize `<context>` section by properties:

```properties
hac.tomcat60.context.reloadable=true
```

Front-end part is built from web-component elements provided by SAP: [UI5 Web Components][1]. It is recommended to use them but nothing limits you from using other UI components from external [Design Systems][4] or [component libraries][5]
# References

* [yhac @SAP Help][2]
* [Adding Functionality to Administration Console][3]
* [UI5 Web Components][1]


[1]: https://sap.github.io/ui5-webcomponents/playground/components
[2]: https://help.sap.com/docs/SAP_COMMERCE/d0224eca81e249cb821f2cdf45a82ace/7854961470a64894af76b8f424c302af.html?locale=en-US&q=yhacext
[3]: https://help.sap.com/docs/SAP_COMMERCE/5c9ea0c629214e42b727bf08800d8dfa/df4994dfb4464ede8ffe61366c9cff5b.html?locale=en-US
[4]: https://github.com/web-padawan/awesome-lit#design-systems
[5]: https://github.com/web-padawan/awesome-lit#component-libraries
[6]: https://github.com/web-padawan/awesome-lit


# License
Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved. This project is licensed under the Apache Software License, version 2.0 except as noted otherwise in the [LICENSE file](LICENSES/Apache-2.0.txt).
