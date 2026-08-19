# Frequently Asked Questions

## Overview

This page provides answers to common questions about the Easy Extension Framework. Questions are organized by topic for easier navigation.

### Question Categories
- [Product Overview](#product-overview) - What Easy Extension Framework is and does
- [Requirements & Compatibility](#requirements--compatibility) - Version, license, and compatibility information
- [Technical Comparison](#technical-comparison) - How Easy Extensions differ from standard SAP Commerce Cloud Extensions
- [Repository & Code](#repository--code) - Where to keep extension code
- [Installation & Setup](#installation--setup) - Getting started with Easy Extension Framework
- [Development & Customization](#development--customization) - Customizing and extending the framework
- [Support & Community](#support--community) - Getting help and support options
- [Contributing](#contributing) - How to contribute to the project

---

## Product Overview

### What is Easy Extension Framework?

Easy Extension Framework is an open-source framework for SAP Commerce Cloud that enables you to quickly extend SAP Commerce Cloud capabilities with runtime and in-app extensibility. Extensions can be installed and uninstalled at runtime without requiring a full deployment cycle.

**Key Characteristics:**

- Open-source and community-driven
- Runtime extensibility for SAP Commerce Cloud
- Implements SAP Commerce Cloud extensions to provide runtime capabilities
- Significantly faster development and deployment compared to traditional extensions

**Source Code**: View the Easy Extension Framework source code in the [GitHub repository](https://github.com/SAP/easy-extension-framework).

### Does Easy Extension Framework require SAP Commerce Cloud?

Yes, Easy Extension Framework is specifically designed to extend and enhance SAP Commerce Cloud capabilities. It cannot be used independently of SAP Commerce Cloud.

---

## Requirements & Compatibility

### Compatibility Requirements

Yes, there are version compatibility requirements for using Easy Extension Framework. 

**Required Information:** Please refer to the [Release Compatibility](compatibility.md) documentation for:
- Compatible SAP Commerce Cloud versions
- Required Java versions
- Supported third-party libraries

### Licensing

**Good news:** Easy Extension Framework is open-source and free to use. 

**Requirement:** You only need a valid SAP Commerce Cloud license. The Easy Extension Framework itself has no additional licensing costs or requirements.

---

## Technical Comparison

### Easy Extensions vs. SAP Commerce Cloud Extensions

Easy Extensions and standard SAP Commerce Cloud Extensions serve different purposes and have distinct characteristics:

| Characteristic | SAP Commerce Cloud Extension | Easy Extension |
|---|---|---|
| **Development Language** | Java, Spring, Ant | Groovy, Gradle |
| **Extensibility Type** | In-App (Compile Time) | In-App (Runtime) |
| **Configuration Storage** | `localextensions.xml` | Easy Repository |
| **Installation Process** | Traditional Build → Package → Deploy | At Runtime |
| **Uninstallation Process** | Traditional Build → Package → Deploy | At Runtime |
| **Best For** | Complex, large-scale developments | Simple features, integrations, connectors |
| **External Libraries** | Supported | Not supported |

### Which Should I Use?

- **Use SAP Commerce Cloud Extensions** for complex customizations and features that cannot be implemented with Easy Extension Framework
- **Use Easy Extensions** for simple pluggable features, integrations, connectors, and scenarios requiring runtime flexibility

**Important Note:** SAP Commerce Cloud Extensions are the traditional, officially supported approach. Easy Extensions are a community-driven open-source alternative. Choose based on your specific use case, complexity requirements, and support expectations.

---

## Repository & Code

### Where Should I Keep Easy Extension Source Code?

Easy Extension source code should **not** be kept with your main commerce repository.

**Instead:** Store your Easy Extension code in an **Easy Repository**. 

**Repository Types Supported:**
- Git-based repositories
- Other repository types (refer to documentation)

**Learn More:** See the [Easy Repository](building-blocks/easy-core/easy-repository/index.md) documentation for supported repository types and setup instructions.

---

## Installation & Setup

### Demo Environment Requirements

**Good news:** You do NOT need a dedicated demo environment for Easy Extension Framework.

**How to Use:**
- Install Easy Extension Framework on top of any existing SAP Commerce Cloud environment
- No separate or specialized environment is required

**Getting Started:** Refer to the [Getting Started Guide](getting-started/index.md) for step-by-step installation instructions.

### Repository Configuration Error

**Symptom:** Error from SAP Commerce Administration Console (hAC) when updating repository to latest from remote:
```
Incorrect value configured for property [...]
```

**Cause:** Unsecured repository configurations

**Solution:** Secure your repository configurations by following the [Securing the Repository Configurations](building-blocks/easy-core/easy-repository/securing-the-repository-configurations.md) guide.

---

## Development & Customization

### Can I Customize Easy Extension Framework?

Yes, Easy Extension Framework is released as open-source and can be customized for your specific needs.

**Important Consideration:** Any local customization may limit your ability to update to newer versions in the future. Plan customizations carefully and consider contributing improvements back to the project.

### What Technologies Does Easy Extension Framework Use?

Easy Extension Framework is built to complement SAP Commerce Cloud and uses the same underlying technologies:

| Component | Technology |
|---|---|
| **SAP Commerce Core** | Java, Spring, Ant |
| **Admin Console (hAC) UI** | Node.js, SAP UI5 Web Components, JavaScript |
| **Easy Extensions** | Apache Groovy |
| **Build System** | Gradle |

---

## Support & Community

### Support Options

**No Official Support:** Easy Extension Framework is released as open-source and does not include enterprise support from SAP. There are no service level agreements (SLAs) guaranteed for this project.

**Community Support Available:** Support is provided by the open-source community on a best-effort basis through the following channels:

| Channel | Purpose | Access | SLA |
|---|---|---|---|
| **GitHub Issues** | Report bugs and request features | [GitHub Issues](https://github.com/SAP/easy-extension-framework/issues) | None - Community driven |
| **Discussion Forum** | General questions and discussions | [GitHub Discussions](https://github.com/SAP/easy-extension-framework/discussions) | None - Community driven |
| **SAP Community** | Broader SAP ecosystem questions | [SAP Community](https://answers.sap.com/) | None - Community driven |

**Important Note:** Community responses are provided on a voluntary basis by community members and may vary in response time, completeness, and accuracy. No guarantees are provided regarding issue resolution timeframes or support availability.

### Release Cycle

**Current Status:** There is no formal release cycle defined yet.

**Community Input:** We welcome feedback and suggestions from community members. Share your thoughts in the [Discussion Forum Topic](https://github.com/SAP/easy-extension-framework/discussions/313).

### Training & Resources

**Official Training:** No formal training programs are currently available.

**Available Resources:**

- Comprehensive documentation (this site)
- Hands-on tutorials and examples
- [Easy Extension Samples](https://github.com/SAP-samples/easy-extension-samples) repository with code examples

---

## Contributing

### How Can I Contribute?

Yes, we invite community members to contribute to Easy Extension Framework!

**Contribution Types:**

- Bug fixes
- Feature enhancements
- Documentation improvements
- Code samples and tutorials
- Issue reporting and discussion

**Getting Started:**

Refer to the [Contributor's Guide](contributor-guide/index.md) for:

- Contribution guidelines and processes
- Code of conduct
- Development setup instructions
- Pull request procedures

---

## Still Have Questions?

**Can't find your answer above?**

1. **Search the Documentation**: Browse the [complete documentation](index.md) for more detailed information
2. **Check Related Sections**: Visit the [Getting Started Guide](getting-started/index.md) or [Developer Guide](developer-guide/index.md)
3. **Ask the Community:** Check existing [GitHub Discussions](https://github.com/SAP/easy-extension-framework/discussions) or open a new discussion if your question hasn't been answered
4. **Report Issues**: Found a bug? Report it on [GitHub Issues](https://github.com/SAP/easy-extension-framework/issues)

We appreciate your interest in Easy Extension Framework and look forward to helping you succeed!
