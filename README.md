# Easy Core

## Overview
This repo contains the core features of *Easy* extensibility framework, the new low-code extensibility suite for SAP Commerce Cloud.

## Git repository feature
With *Easy Core*, you can implement your customizations as JavaScript CommonJS modules. Then, you can deploy your scripts at runtime from your Git repository. 

### How to configure

To configure your repo, add the following properties in your *local.properties* file

```Groovy
easycore.javascript_modules.uri=
easycore.javascript_modules.repoBranch=
```
Here is an example of Repo that contains pre-built JS modules for SAP Commerce Cloud: (https://github.com/YannickRobin/hybris_modules.git)

### How to pull the repo

To pull your repo, execute the following command from HAC:
```Groovy
gitService.pullRepo();
```
### Hello World
See an Hello World module example here: (https://github.com/YannickRobin/hybris_modules/tree/main/helloworld)
