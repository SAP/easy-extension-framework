# Easy Core

## Overview
This repo contains the core features of *Easy* extensibility framework, the new low-code extensibility suite for SAP Commerce Cloud.

## Git repository feature
With *Easy Core*, you can implement your customizations as *Easy Modules* and deploy at runtime on SAP Commerce Cloud from your Git repository. 

### How to configure

To configure your repo, add the following properties in your *local.properties* file

```
easy.extensions_repo.url=
easy.extensions_repo.branch=
```

Here is an example of repo that contains pre-built *Easy Extensions* for SAP Commerce Cloud that you can use for testing purpose: 
```
easy.extensions_repo.url=https://github.com/YannickRobin/easy_extensions_demo
easy.extensions_repo.branch=
```

Check the _Hello World_ extension here: https://github.com/YannickRobin/easy_extensions_demo/tree/main/helloworld
