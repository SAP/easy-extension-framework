# Easy Type
Easy type is the component of *Easy Extension Framework* that enables creating new types or enhancing existing types in SAP Commerce Cloud. This document describes the processes for creating or modifying following types at runtime:
* [Easy Collection](./easy-collection-types.md)
* [Easy Item Type](./easy-item-types.md)
* [Easy Enumerations](#easy-enumerations)
* [Easy Map Types](#easy-map-types)

## The Easy Type Manifest
An Easy extension contains the Easy type in its manifest file named as `easytypes.json`. The structure of `easytypes.json` is inspired from the `items.xml` configuration file in SAP Commerce Cloud extension framework.

The structure of `easytypes.json` is as decribed below:
```json
{
    // Array of collection types
    "collectiontypes" : [ 
        { 
            // Definition for individual collection type           
        }
    ],
    // Array of enumeration types
    "enumtypes" : [
        { 
            // Definition of enum type
        }
    ],
    // Array of map types
    "maptypes" : [
        { 
            // Definition of map type
        }
    ],
    // Array of relations
    "relations" : [
        { 
            // Definition of relation
        }
    ],
    // Array of item types
    "itemtypes" : [
        {
            // Definition of item type
        }
    ]
}
```

Once you have defined or modified `easytypes.json` in your Easy extension, you need to install the extension to deploy your changes.

## Backoffice Configurations for Easy Types
The Backoffice requires few adjustments to support the Easy types. To make sure that you are able to define the Backoffice configurations for your Easy types, configure the backoffice configurations for your Easy type as explained at [Easy Backoffice Configuration](/docs/easy_backoffice_configuration.md)

## Examples
Please refer to the [easy extension samples](https://github.tools.sap/cx-boosters/easy-extension-samples/tree/main/easytype)

## Open Issues / Enhancements
- [Easy Type issues](https://github.tools.sap/cx-boosters/easy-extensibility-framework/labels/easytype)

## Raising an issue related to easy type
1. Create a [new issue in github](https://github.tools.sap/cx-boosters/easy-extensibility-framework/issues/new)
2. Assign `easytype` label to the issue.
