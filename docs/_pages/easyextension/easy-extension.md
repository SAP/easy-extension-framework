---
title: Easy Extension
---

An Easy Extension is an encapsulated piece of software code that extends SAP Commerce Cloud functionality by either modifying existing features, or introducing new features. With an Easy Extension, you link up in one place all of the functionality that covers a certain field of use.

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

## How is an Easy Extension different from the Regular SAP Commerce Cloud Extensions
The difference between the SAP Commerce Cloud Extension and an Easy Extension can be understood from the following table:

| Characteristics        |SAP Commerce Cloud Extension | Easy Extension        |
|------------------------|-----------------------------|-----------------------|
| Development Frameworks | Java, Spring, Ant           | Groovy, Gradle        |
| Extensibility Type     | In-App (Compile Time)       | In-App (Runtime)      |
| Configuration          | Inside `localextensions.xml`| In an [Easy Repository]({{site.baseurl}}/easy-core#easy-repository)|
| Installation           | Traditional Build>Package>Deploy | At Runtime|
| Uninstallation         | Traditional Build>Package>Deploy | At Runtime|
| Recommended for        | Complex large developments  | Simple Pluggable features, Integrations, Connectors, etc. |
| Inclusion of External Libraries Supported| Yes | No


## Contents of an Easy Extension
An Easy Extension is a folder/directory structure (similar to an eclipse project / intellij idea module) that can contain:
- Groovy based main source code classes (inside `src/main/groovy`) - ***Optional***
- Groovy based test source code classes (inside `src/test/groovy`) - ***Optional***
- A manifest definition defining meta information for the Easy Extension (`easy.json`) - ***Mandatory***
- A properties file to set some properties in SAP Commerce Cloud  (`easy.properties`) - ***Optional***
- A type definitions descriptor to define the SAP Commerce Cloud types (`easytypes.json`) - ***Optional***
- ImpEx scripts to execute during installation / uninstallation of the Easy Extension (inside `impex`) - ***Optional***
- Backoffice configurations & localization (inside `backoffice`) - ***Optional***
- Groovy based bean definition & declaration script (`EasyBeans.groovy`) - ***Optional***
- Groovy based script to execute after installation of the easy extension (`Init.groovy`) - ***Optional***

## Structure of an Easy Extension
The structure of an Easy Extension looks as:

    ![Easy Extension Structure]({{ site.baseurl }}/assets/images/easy-extension/easy-extension-structure.png)