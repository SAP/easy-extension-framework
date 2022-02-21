# Easy Core

## Overview
This repo contains the core features of *Easy* extensibility framework, the new extensibility suite for SAP Commerce Cloud.
The objective of *Easy* is to reduce the time to value of SAP Commerce Cloud projet by improving development productivity and developer experience.

With *Easy*, you can implement your customizations as *Easy Extensions* and deploy them at runtime on SAP Commerce Cloud from your Git repository. 

## How to configure

To configure your repo, add the following properties in your *local.properties* file

```
easy.extensions_repo.url=
easy.extensions_repo.branch=
```

Here is an example of repo that contains pre-built *Easy extensions* for SAP Commerce Cloud that you can use for testing purpose: 
```
easy.extensions_repo.url=https://github.com/YannickRobin/easy_extensions_demo
easy.extensions_repo.branch=
```

Check the _Hello World_ extension here: https://github.com/YannickRobin/easy_extensions_demo/tree/main/helloworld

## How to deploy

To deploy *Easy Extensions*:
- Connect to HAC
- Go to *Easy* > *Extensions*
- Click *Redeploy Extensions*

## Easy extension
To be documented.
![Easy tab in HAC](/docs/hac_easy_1.png)

## Easy beans
To be documented.

## Advanced properties

You can configure the following properties in your *local.properties* file

| Property      | Default       | Comments      |
| ------------- | ------------- | ------------- |
| **easy.loadextensions.startup.enabled** | **true**  |  If **false**, *Easy extensions* will not be deployed at startup |
| **easy.loadextensions.parrallelism**  | Number of processors of the machine | Indicate the number of threads the server will use to deploy *Easy extensions* |
| **easy.applicationcontext.include.enabled**  | **false**  | By default, *Easy beans* are loaded for all web applications during deployment. By setting this property to **true**, only web applications indicated in **easy.applicationcontext.include.list** will have *Easy beans* reloaded |
| **easy.applicationcontext.include.list**  | No value | List all web applications that should load *Easy beans* separated by a coma (ex: */easyrest,/easyreport*).  |
