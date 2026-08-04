# Overview

**Easy Extension Framework** is a lightweight, open-source framework for creating and deploying runtime extensions for SAP Commerce Cloud.

Traditional SAP Commerce development requires a full build and server restart for every code change — a cycle that can take many minutes and significantly slow down iteration. Easy Extension Framework eliminates this bottleneck by allowing developers to deploy extensions **dynamically at runtime**, without any build or restart. The same mechanism works on SAP Commerce Cloud, enabling small changes to reach a production environment in a matter of minutes.

## Building Blocks

Easy Extension Framework is composed of the following modules. Each module can be used independently or combined to cover a broad range of customization scenarios.

<div class="grid cards" markdown>

-   :material-cube-outline:{ .lg .middle } **Easy Core**

    ---

    Provides the foundation for all Easy modules. Manages Easy Repositories and Easy Extensions, exposes the one-click installer in SAP Commerce Administration Console, and fires lifecycle events.

    [:octicons-arrow-right-24: Easy Core](building-blocks/easy-core/index.md)

-   :material-api:{ .lg .middle } **Easy REST**

    ---

    Create and expose REST APIs or incoming webhooks at runtime. Supports SSL, Basic, JWT, and OAuth 2.0 authentication, request validation, and automatic Swagger documentation.

    [:octicons-arrow-right-24: Easy REST](building-blocks/easy-rest/index.md)

-   :material-connection:{ .lg .middle } **Easy REST OCC**

    ---

    Extend the SAP Commerce OCC API layer at runtime using Easy REST, without touching the core platform.

    [:octicons-arrow-right-24: Easy REST OCC](building-blocks/easy-rest/easy-rest-occ.md)

-   :material-table-edit:{ .lg .middle } **Easy Type**

    ---

    Extend the SAP Commerce type system at runtime. Create item types, subtypes, enumerations, collection types, map types, and relations — all without restarting the server.

    [:octicons-arrow-right-24: Easy Type](building-blocks/easy-type/index.md)

-   :material-view-dashboard-outline:{ .lg .middle } **Easy Backoffice**

    ---

    Apply Backoffice Cockpit configuration changes at runtime. Add or override cockpit configuration for new and existing types, and update Backoffice labels dynamically.

    [:octicons-arrow-right-24: Easy Backoffice](building-blocks/easy-backoffice.md)

</div>

## Getting Started

If you are new to Easy Extension Framework, follow these steps:

1. Read the [Getting Started](getting-started/index.md) guide for an end-to-end orientation.
2. Install the framework using the [installation guide](getting-started/install-for-existing-setup.md).
3. Deploy your first Easy Extension from the [Easy Extension Samples](https://github.com/SAP-samples/easy-extension-samples) repository.

!!! tip "Sample Repository"
    The sample repository contains a ready-to-run demo extension that illustrates the core concepts without requiring any prior setup beyond the framework installation.

## Tutorial

The step-by-step [tutorial](https://github.com/SAP-samples/easy-extension-samples/tree/main/easy-tutorial-step1) walks you through creating a complete Easy Extension from scratch — from project structure and Spring bean registration to ImpEx loading and runtime deployment.

## Compatibility and Releases

- **Supported platform:** SAP Commerce Cloud 2211-jdk.6 or higher. See [Compatibility](compatibility.md) for the full list of compatible third-party libraries.
- **Current release:** See [Release Information](release-information.md) for what is new, installation notes, and upgrade instructions.

## Microservices Architecture with SAP BTP, Kyma Runtime

Easy Extension Framework is well suited for a microservices approach where complex customizations are decoupled into smaller, independently deployable services running on SAP BTP, Kyma Runtime.

!!! info "Architecture pattern"
    - **Custom services** on Kyma encapsulate domain-specific logic and can be developed, scaled, and deployed independently.
    - **SAP Commerce Cloud** acts as the central orchestrator, coordinating interactions between services.
    - **Easy Extension Framework** provides lightweight connectors that wire Kyma services into SAP Commerce Cloud at runtime — without a platform rebuild.

## Marketplace Vision

The long-term vision for Easy Extension Framework is a marketplace where developers and partners can publish and discover reusable add-ons that extend SAP Commerce Cloud. This will provide businesses with a curated catalogue of community and partner extensions that can be installed with minimal effort.

## Support, Feedback, and Contributing

- :octicons-bug-16: **Bug reports & feature requests** — [GitHub Issues](https://github.com/SAP/easy-extension-framework/issues)
- :octicons-comment-discussion-16: **Community discussions** — [GitHub Discussions](https://github.com/SAP/easy-extension-framework/discussions)
- :octicons-repo-16: **Contribution guidelines** — [Contributor Guide](contributor-guide/index.md)
- :material-scale-balance: **Code of Conduct** — [Code of Conduct](contributor-guide/code-of-conduct.md)

Contributions and feedback are always welcome. Please review the [Contributor Guide](contributor-guide/index.md) for information on how to get involved.

## Licensing

Copyright © 2025 SAP SE or an SAP affiliate company and Easy Extension Framework contributors. All rights reserved.

Please see the [LICENSE](https://github.com/SAP/easy-extension-framework/blob/main/LICENSE) file for copyright and license information. Detailed information including third-party components and their licensing is available via the [REUSE](https://api.reuse.software/info/github.com/SAP/easy-extension-framework) tool.
