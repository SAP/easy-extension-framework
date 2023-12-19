# Easy Extension Framework
[![Build documentation](https://github.com/SAP/easy-extension-framework/actions/workflows/deploy.yml/badge.svg)](https://github.com/SAP/easy-extension-framework)
[![Publish to SAP Github Tools](https://github.com/SAP/easy-extension-framework/actions/workflows/publish-to-github-tools-sap.yml/badge.svg)](https://github.com/SAP/easy-extension-framework)
[![REUSE status](https://api.reuse.software/badge/github.com/SAP/easy-extension-framework)](https://api.reuse.software/info/github.com/SAP/easy-extension-framework)

## About this project

**Easy Extension Framework** is a cutting-edge, lightweight framework designed specifically for creating runtime extensions for SAP Commerce Cloud.

Frustrated with the delays caused by building and restarting SAP Commerce for every code modification?

Easy comes to the rescue with its primary goal of boosting development productivity and elevating the overall developer experience. With Easy extensions, developers gain the power to deploy extensions dynamically at runtime, eliminating the need for time-consuming build and restart cycles.

The same approach can be applied to deploy changes on SAP Commerce Cloud, enabling the deployment of an Easy extension in a matter of minutes.
Imagine the freedom and agility of being able to swiftly deploy small changes to your production environment on SAP Commerce Cloud.

## Private Preview

At this stage, this project is still in Private Preview for Early Adopters so we can collect internal feedback and mature the solution. The project is not released Open Source yet. DO NOT SHARE THIS LINK EXTERNALLY.

This repository is only available to SAP employees who have linked their github.com personal account with their SAP identity and joined the SAP organizations on GitHub. See https://wiki.one.int.sap/wiki/display/ospodocs/Self-Service+for+Joining+an+SAP+GitHub+Organization.

## Documentation

The official public documentation of Easy can be found here: https://sap.github.io/easy-extension-framework/.

## Getting started

**Easy** repository contains the following building blocks:
* [Easy Core](/docs/easycore/README.md) - Develop *Easy Extension* and deploy with “One-Click” installation button on SAP Commerce Cloud
* [Easy REST](/docs/easyrest/README.md) - Expose Commerce API at runtime
* [Easy Type](/docs/easytype/README.md) - Extend Type System at runtime
* [Easy Backoffice](/docs/easybackoffice/README.md) - Change Backoffice configuration at runtime

If you are new to Easy, we highly recommend starting your journey by exploring the comprehensive [Easy Core documentation](/docs/easycore/README.md).

Once you have gained a solid understanding of Easy's concepts and principles, the next step is to install Easy and deploy your first extension, the demo Easy extension from our sample repository located at [https://github.tools.sap/cx-boosters/easy-extension-samples](https://github.com/SAP-samples/easy-extension-samples).

## Tutorial

In this tutorial, we will guide you through the process of creating and developing a complete Easy extension: https://github.tools.sap/cx-boosters/easy-extension-samples/tree/main/easy-tutorial-step1.

## Enabler for microservices architecture with SAP BTP, Kyma Runtime

We encourage using Easy to decouple complex customizations into smaller, loosely coupled services that are independently deployable and scalable with SAP BTP, Kyma Runtime.

In this architecture, SAP Commerce Cloud plays a crucial role in orchestrating the custom services. With this setup, you can concentrate your development efforts on creating independent services that encompass your complex logic. Easy, on the other hand, allows you to seamlessly connect these services with SAP Commerce Cloud by building lightweight connectors.

By leveraging SAP Commerce Cloud as the central orchestrator, you can effectively coordinate and manage the interactions between various services. This approach enables you to design and develop your custom services in a modular and independent manner, focusing on the specific functionalities they provide.

## Marketplace for SAP Commerce Cloud

Our vision for the future of Easy is to empower developers and partners to build and share innovative add-ons that extend the functionality of SAP Commerce Cloud.

By creating a marketplace, we aim to provide a centralized platform where businesses can discover and access a wide range of valuable extensions for their SAP Commerce Cloud implementations.

## Support, Feedback, Contributing

This project is open to feature requests/suggestions, bug reports etc. via [GitHub issues](../../issues). Contribution and feedback are encouraged and always welcome. For more information about how to contribute, the project structure, as well as additional contribution information, see our [Contribution Guidelines](CONTRIBUTING.md).

## Code of Conduct

We as members, contributors, and leaders pledge to make participation in our community a harassment-free experience for everyone. By participating in this project, you agree to abide by its [Code of Conduct](CODE_OF_CONDUCT.md) at all times.

## Licensing
Copyright (c) 2023 SAP SE or an SAP affiliate company and **Easy Extension Framewok** contributors. All rights reserved. Please see our [LICENSE](LICENSE) for copyright and license information. Detailed information including third-party components and their licensing/copyright information is available [via the REUSE tool](https://api.reuse.software/info/github.com/SAP/easy-extension-framework).
