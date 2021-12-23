# Easy Core

## Overview
This repo contains the core features of *Easy* extensibility framework, the new low-code extensibility suite for SAP Commerce Cloud.

## Git repository feature
With *Easy Core*, you can implement your customization as Java Script CommonJS modules. Then, you can deploy your scripts at runtime from your Git repository. 

### How to configure

To configure your repo, add the following properties in your *local.properties* file

```Groovy
easycore.javascript_modules.uri=https://github.com/YannickRobin/hybris_modules.git
easycore.javascript_modules.repoBranch=
```

### How to pull the repo

To pull your repo, execute the following command from HAC:
```Groovy
gitService.pullRepo();
```