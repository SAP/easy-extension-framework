# Compatibility

## Overview

This page documents the compatibility information for the current release, including supported versions of SAP Commerce Cloud, third-party libraries, and important backward compatibility considerations.

---

## SAP Commerce Cloud

### Supported Versions

The Easy Extension Framework is compatible with the following SAP Commerce Cloud versions:

- **Version**: 2211-jdk21.* releases
- **Java Runtime**: JDK 21

### Compatibility Scope

This release has been tested and verified to work with the specified SAP Commerce Cloud versions listed above. Compatibility with other versions cannot be guaranteed.

---

## Third Party Libraries

### Overview

The Easy Extension Framework is compatible with all third-party libraries supported by SAP Commerce Cloud. Additionally, this release has been explicitly tested and is compatible with the following third-party libraries:

### Library Dependencies

| Library Name | Artifact | Version | Purpose |
|---|---|---|---|
| **Java JWT** | `com.auth0:java-jwt` | 4.5.2 | JWT token-based authentication |
| **JGit Core** | `org.eclipse.jgit:org.eclipse.jgit` | 7.6.0.202603022253-r | Git operations for Easy Git Repository |
| **Rest Assured** | `io.rest-assured.rest-assured` | 5.5.6 | Easy Rest Tests |

### Library Categories

| Category | Libraries | Purpose |
|---|---|---|
| **Authentication** | Java JWT | Secure token-based authentication mechanisms |
| **Version Control** | JGit Core | Git repository operations and management |
| **Testing** | Rest Assured | Testing of Easy REST services |

---

## Backward Compatibility

### Important Notice

This is the first public release of Easy Extension Framework. There is no prior public release to migrate from.

If you developed Easy Extensions against a pre-release or internal build, verify that your extensions conform to the current extension structure before installing them. For guidance on the current structure, refer to the [Easy Extension](building-blocks/easy-core/easy-extension/index.md) documentation.

---

## Compatibility Verification

To verify compatibility of your environment:

1. **Check SAP Commerce Cloud Version**: Confirm your installation matches the supported versions (2211-jdk21.*)
2. **Verify Java Version**: Ensure JDK 21 is installed and active
3. **Validate Dependencies**: Confirm all third-party libraries match the documented versions
4. **Review Extension Structure**: For existing extensions, validate they conform to the current structure requirements

For assistance with compatibility issues, refer to the [Frequently Asked Questions](frequently-asked-questions.md) or the specific component documentation.