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

## How to reload Easy beans
To reload beans should be used only with a local installation where you have direct access to the files and where you want to directly reload Groovy code without committing your changes into the repository and redeploy the full extension.

To reload *Easy beans*:
- Connect to HAC
- Go to *Easy* > *Extensions*
- Click *Reload beans*

## Easy extension

Below is the structure expected for an *Easy extension*:

<img src="docs/easy_extension_structure.png"  width="600">

### 1 - Easy extension definition file

**easy.json** is the definiton file of the *Easy extension*, it contains the information below.

| Property      | Mandatory       | Default       | Comments      |
| ------------- | ------------- | ------------- | ------------- |
| **name** | Yes | No value | The name of the *Easy extension* |
| **version** | Yes | No value | The version of the *Easy extension* |
| **groovy_main_path** | No | The root folder of the extension | The folder where is localed the Groovy code for execution |
| **groovy_test_path** | No | The root folder of the extension | The folder where is localed the Groovy files for testing |
| **Init** | No | **Init.groovy** | The name of the Groovy script to execute each time the extension is deployed |

Below is an example:
```
{
    "name" : "helloworld",
    "version" :  "0.0.1",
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
| **easy.applicationcontext.include.enabled**  | **false**  | By default, *Easy beans* are loaded for all web applications during deployment. By setting this property to **true**, only web applications indicated in **easy.applicationcontext.include.list** will have *Easy beans* reloaded. Restricting the list of web application is recommended to reduce the time of deployment. |
| **easy.applicationcontext.include.list**  | No value | List all web applications separated by a coma that should load *Easy beans* (ex: */easyrest,/easyreport*).  |


## Errors

Found error while running validate, reload beans, redeploy extensions

```
INFO  [ForkJoinPool-9-worker-27] [DefaultImportService] Starting import synchronous using cronjob with code=0000099F
INFO  [ForkJoinPool-9-worker-27] (0000099F) [ImpExImportJob] Starting ImpEx cronjob "ImpEx-Import"
INFO  [ForkJoinPool-9-worker-27] (0000099F) [Importer] Finished 1 pass in 0d 00h:00m:00s:015ms - processed: 5, no lines dumped (last pass 0)
INFO  [ForkJoinPool-9-worker-27] [DefaultImportService] Import was successful (using cronjob with code=0000099F)
ERROR [ForkJoinPool-9-worker-13] [DefaultEasyExtensionService] Load beans for Easy Extension flexiblesearch failed
groovy.util.ResourceException: Cannot open URL: file:/Users/i303764/SAPDevelop/src/cx-boosters/env/commerce-cloud-emea-sandbox/core-customize/hybris/temp/hybris/easy_extensions/flexiblesearch/EasyBeans.groovy
	at groovy.util.GroovyScriptEngine.getResourceConnection(GroovyScriptEngine.java:406) ~[groovy-2.5.5.jar:2.5.5]
	at groovy.util.GroovyScriptEngine.loadScriptByName(GroovyScriptEngine.java:541) ~[groovy-2.5.5.jar:2.5.5]
	at groovy.util.GroovyScriptEngine.createScript(GroovyScriptEngine.java:601) ~[groovy-2.5.5.jar:2.5.5]
	at groovy.util.GroovyScriptEngine.run(GroovyScriptEngine.java:588) ~[groovy-2.5.5.jar:2.5.5]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.loadBeansWithGroovyEngine(DefaultEasyExtensionService.java:425) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.loadBeans(DefaultEasyExtensionService.java:372) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.loadBeans(DefaultEasyExtensionService.java:316) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.initExtension(DefaultEasyExtensionService.java:246) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.loadEasyExtension(DefaultEasyExtensionService.java:230) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.loadEasyExtension(DefaultEasyExtensionService.java:183) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.lambda$4(DefaultEasyExtensionService.java:165) ~[classes/:?]
	at java.util.stream.ForEachOps$ForEachOp$OfRef.accept(ForEachOps.java:183) [?:?]
	at java.util.stream.ReferencePipeline$2$1.accept(ReferencePipeline.java:177) [?:?]
	at java.util.stream.ReferencePipeline$2$1.accept(ReferencePipeline.java:177) [?:?]
	at java.util.Spliterators$ArraySpliterator.forEachRemaining(Spliterators.java:948) [?:?]
	at java.util.stream.AbstractPipeline.copyInto(AbstractPipeline.java:484) [?:?]
	at java.util.stream.ForEachOps$ForEachTask.compute(ForEachOps.java:290) [?:?]
	at java.util.concurrent.CountedCompleter.exec(CountedCompleter.java:746) [?:?]
	at java.util.concurrent.ForkJoinTask.doExec(ForkJoinTask.java:290) [?:?]
	at java.util.concurrent.ForkJoinPool$WorkQueue.topLevelExec(ForkJoinPool.java:1020) [?:?]
	at java.util.concurrent.ForkJoinPool.scan(ForkJoinPool.java:1656) [?:?]
	at java.util.concurrent.ForkJoinPool.runWorker(ForkJoinPool.java:1594) [?:?]
	at java.util.concurrent.ForkJoinWorkerThread.run(ForkJoinWorkerThread.java:183) [?:?]
ERROR [ForkJoinPool-9-worker-13] [DefaultEasyExtensionService] Load beans for Easy Extension flexiblesearch failed
groovy.util.ResourceException: Cannot open URL: file:/Users/i303764/SAPDevelop/src/cx-boosters/env/commerce-cloud-emea-sandbox/core-customize/hybris/temp/hybris/easy_extensions/flexiblesearch/EasyBeans.groovy
	at groovy.util.GroovyScriptEngine.getResourceConnection(GroovyScriptEngine.java:406) ~[groovy-2.5.5.jar:2.5.5]
	at groovy.util.GroovyScriptEngine.loadScriptByName(GroovyScriptEngine.java:541) ~[groovy-2.5.5.jar:2.5.5]
	at groovy.util.GroovyScriptEngine.createScript(GroovyScriptEngine.java:601) ~[groovy-2.5.5.jar:2.5.5]
	at groovy.util.GroovyScriptEngine.run(GroovyScriptEngine.java:588) ~[groovy-2.5.5.jar:2.5.5]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.loadBeansWithGroovyEngine(DefaultEasyExtensionService.java:425) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.loadBeans(DefaultEasyExtensionService.java:372) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.loadBeans(DefaultEasyExtensionService.java:316) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.initExtension(DefaultEasyExtensionService.java:246) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.loadEasyExtension(DefaultEasyExtensionService.java:230) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.loadEasyExtension(DefaultEasyExtensionService.java:183) ~[classes/:?]
	at com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService.lambda$4(DefaultEasyExtensionService.java:165) ~[classes/:?]
	at java.util.stream.ForEachOps$ForEachOp$OfRef.accept(ForEachOps.java:183) [?:?]
	at java.util.stream.ReferencePipeline$2$1.accept(ReferencePipeline.java:177) [?:?]
	at java.util.stream.ReferencePipeline$2$1.accept(ReferencePipeline.java:177) [?:?]
	at java.util.Spliterators$ArraySpliterator.forEachRemaining(Spliterators.java:948) [?:?]
	at java.util.stream.AbstractPipeline.copyInto(AbstractPipeline.java:484) [?:?]
	at java.util.stream.ForEachOps$ForEachTask.compute(ForEachOps.java:290) [?:?]
	at java.util.concurrent.CountedCompleter.exec(CountedCompleter.java:746) [?:?]
	at java.util.concurrent.ForkJoinTask.doExec(ForkJoinTask.java:290) [?:?]
	at java.util.concurrent.ForkJoinPool$WorkQueue.topLevelExec(ForkJoinPool.java:1020) [?:?]
	at java.util.concurrent.ForkJoinPool.scan(ForkJoinPool.java:1656) [?:?]
	at java.util.concurrent.ForkJoinPool.runWorker(ForkJoinPool.java:1594) [?:?]
	at java.util.concurrent.ForkJoinWorkerThread.run(ForkJoinWorkerThread.java:183) [?:?]
```