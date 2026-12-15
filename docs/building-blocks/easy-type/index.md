# Easy Type

## Overview

Easy Type is a core component of the *Easy Extension Framework* that simplifies creating new types and enhancing existing types in SAP Commerce Cloud. Instead of traditional XML configuration files, Easy Type provides a modern, JSON-based approach to type definition and management.

This guide covers:
- The different types of Easy Types available
- How to structure your type definitions
- How to deploy and configure types in your Easy Extension

---

## Supported Easy Types

Easy Extension Framework supports four primary type categories:

| Type | Purpose | Documentation |
|------|---------|---|
| **Easy Collection** | Define collection types for grouping related items | [View Details](easy-collection-types.md) |
| **Easy Item Type** | Create custom item types with attributes and relationships | [View Details](easy-item-types.md) |
| **Easy Enumeration** | Define enumeration types with predefined values | [View Details](easy-enumerations.md) |
| **Easy Map Type** | Create map-based types for key-value pair structures | [View Details](easy-map-types.md) |

Each type serves a specific purpose in your extension architecture and can be combined to create complex, well-structured data models.

---

## The Easy Type Manifest

### Structure Overview

Easy Type definitions are stored in a manifest file named `easytypes.json` located in your Easy Extension. The structure and naming conventions of this file are inspired by the `items.xml` configuration file used in the SAP Commerce Cloud extension framework.

### Manifest Format

The complete structure of `easytypes.json` is organized into five primary sections:

```JSON
{
    "collectiontypes" : [ 
        {}
    ],
    "enumtypes" : [
        {}
    ],
    "maptypes" : [
        {}
    ],
    "relations" : [
        {}
    ],
    "itemtypes" : [
        {}
    ]
}
```

### Manifest Sections Explained

| Section | Purpose | Contents |
|---------|---------|---|
| `collectiontypes` | Defines collection type definitions | Easy Collection configurations |
| `enumtypes` | Defines enumeration type definitions | Easy Enumeration configurations |
| `maptypes` | Defines map type definitions | Easy Map Type configurations |
| `relations` | Defines relationships between types | Type association and cardinality rules |
| `itemtypes` | Defines item type definitions | Easy Item Type configurations with attributes |

### Deployment

Once you have defined or modified the `easytypes.json` file in your Easy Extension, you must install or reinstall the extension to deploy your type changes. The installation process processes the manifest and registers all defined types within your SAP Commerce Cloud instance.

---

## Backoffice Configuration

### Overview

To make your Easy Types visible and manageable in the SAP Commerce Backoffice, additional configuration is required. The Backoffice requires specific metadata and settings to properly display and interact with your custom types.

### Configuration Steps

For detailed instructions on configuring Backoffice support for your Easy Types, refer to the [Easy Backoffice Configuration](../easy-backoffice.md) guide. This includes:
- Setting up UI elements for type management
- Configuring permissions and access control
- Defining display properties and validation rules

---

## Next Steps

- **Getting Started**: Choose a type from the [Supported Easy Types](#supported-easy-types) section above
- **Backoffice Setup**: Configure Backoffice UI following the [Backoffice Configuration](#backoffice-configuration) section
- **Best Practices**: Review individual type documentation for recommended patterns and conventions