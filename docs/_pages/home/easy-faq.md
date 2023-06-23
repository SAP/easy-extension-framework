---
title: Frequently Asked Questions
---

This page answers the frequently asked questions about Easy Extension Framework

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

## What is Easy Extension Framework?
Easy Extension Framework is an open-source framework for SAP Commerce Cloud that allows you to quickly extend SAP Commerce Cloud and installe/uninstall at runtime. Easy Extension Framework is written by implementing SAP Commerce Cloud extensions to enable runtime and in-app extensibility.

You can view the Easy Extension Framework source code in this [GitHub repository](https://github.com/SAP/easy-extension-framework).

## Does Easy Extension Framework require SAP Commerce Cloud?
Yes, Easy Extension Framework is designed to extend SAP Commerce Cloud capabilities.

## Do I need to have a particular version of SAP Commerce Cloud to use Easy Extension Framework?
Yes, there are compatibility requirements. Please refer to the [Release Compatibility]({{site.baseurl}}/release-compatibility/) documentation. 

## Are there any licensing requirements to use Easy Extension Framework?
No, Easy Extension Framework is availabl Open-Source. As long as you have an SAp Commerce Cloud license, you can install Easy Extension Framework on top of it.

## How does Easy Extensions differe from the Standard SAP Commerce Cloud Extensions?
The difference between the SAP Commerce Cloud Extension and an Easy Extension can be understood from the following table:

<u><strong>Table</strong> | Difference between SAP Commerce Cloud Extension and an *Easy Extension*</u>

| Characteristics        |SAP Commerce Cloud Extension | Easy Extension        |
|------------------------|-----------------------------|-----------------------|
| Development Frameworks | Java, Spring, Ant           | Groovy, Gradle        |
| Extensibility Type     | In-App (Compile Time)       | In-App (Runtime)      |
| Configuration          | Inside `localextensions.xml`| In an [Easy Repository]({{site.baseurl}}/easy-repository)|
| Installation           | Traditional Build>Package>Deploy | At Runtime|
| Uninstallation         | Traditional Build>Package>Deploy | At Runtime|
| Recommended for        | Complex large developments  | Simple Pluggable features, Integrations, Connectors, etc. |
| Inclusion of External Libraries Supported| Yes | No|

## Are there any limitations while using Easy Extension Framework?
Please refer to the [Known Issues]({{site.baseurl}}/known-issues) documentation.

## Does SAP recommend not to develop features in SAP Commerce Cloud Extensions?
No, while, Easy Extensions can enable to extend the SAP Commerce Cloud features at runtime. The SAP Commerce Cloud standard Extensoin concept still remains valid for complex customizations and any scenarios that can not be implemented with Easy Extension Framework.

## Where do we keep the Source Code for Easy Extensions?
There is no need to keep the Easy Extension code with your main commerce source code repository. Your Easy Extension code needs to be kept in a Easy Repository. Please refer to the [Easy Repository]({{site.baseurl}}/easy-repository/) documentation to know more about supported repository types.

## Is there a demo environment available for Easy Extension Framework?
There is no need to have a dedicated demo environment for Easy Extension Framework. This can be installed on top of any existing SAP Commerce Cloud Environment. For installation instructions please refer to [Getting Started]({{site.baseurl}}/getting-started/) documentation.

## Can I customize Easy Extension Framework?
Yes, as it is released Open-Source. You are free to customize it for your needs. However, any local customization may limit the upgradability of your customized version.

## What type of support is available for Easy Extension Framework from SAP?
As the Easy Extension Framework is released Open-Source, there is no enterprise support available from SAP Support. However, you can raise the issue via [Github Issues](https://github.com/SAP/easy-extension-framework/issues). You may also get the support from the [SAP Community](https://answers.sap.com/).

## What is the Release Cycle for Easy Extension Framework?
There is no release cycle defined yet. We are open to feedback from the community members to provide suggestions by commenting at [Release Cycle for Easy Extension Framework](https://github.com/SAP/easy-extension-framework/issues/61).

## What technologies does Easy Extension Framework use?
Easy Extension Framework is developed to complement SAP Commerce Cloud. Hence, it use the same technologies as SAP Commerce Cloud use. The SAP Commerce Administration Console UI development uses Node JS, SAP UI5 Web Components and JavaScript.

`Groovy` is used for developing the `Easy Extensions`

## Are there any trainings or enablements available for Easy Extension Framework?
There are no explicit training or enaqblements yet. However, there are tutorials with ample documentation available in the [Easy Extension Samples](https://github.com/SAP-samples/easy-extension-samples) git repository.

## Can I contribute to Easy Extension Framework Open Source project? If yes, How?
Yes, we invite community members to contribute to the project. Please refer to the [Contributor's Guide]({{site.baseurl}}/contributors-guide/) for more information.

