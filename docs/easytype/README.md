# Easy Type

## Description
This document explains how to create easy types (Item types / enumeration types or attributes created at run-time) in an easy extension.

## Creating an Easy Item Type
Following are the steps to create a new easy item type:
* Create a new easy extension or use your existing easy extension. For more info on easy extensions, please refer to: [Developer Guide](/docs/developer_guide.md)
* Create the Item type as an instance of `Composed Type` and it's attributes as instances of `AttributeDescriptor` in `easy.impex` script of your easy extension. 
* Create the `Model` class implementation for your custom type in your easy extention
* Add the import statement for your `model` class in the init script of your easy extension i.e. `Init.groovy`.
* Register the `ItemModelConverter` for your `type` and `model` class.
* Register your `model` class to `easyTypesRegistry`.

## Adding an attribute at run time to an existing type
To add an attribute to an existing type:
* Create a new easy extension or use your existing easy extension. For more info on easy extensions, please refer to: [Developer Guide](/docs/developer_guide.md)
* Create the instance of `AttributeDescriptor` in `easy.impex` script of your easy extension. 
* Use the existing `model` class and to get/set properties to the model use `modelService.getAttributeValue(..)` and `modelService.setAttributeValue(..)` methods.

## Creating an Easy Enumerations
Easy enumerations can be added using easy types. Following are the steps to create a new easy enumeration:
* Create a new easy extension or use your existing easy extension. For more info on easy extensions, please refer to: [Developer Guide](/docs/developer_guide.md)
* Create the Enumeration as an instance of `Enumeration Meta Type`
* Define the enumeration values as instance of your EnumerationType itself.
* Register your `model` class to `easyTypesRegistry`.

## Localization of Easy Types and attributes
To localize the easy types and attributes, define the localized `name` and `description` for your easy types and their attributes in the `easy.impex` file of the easy extension

## Backoffice Configurations for Easy Types
The backoffice requires few adjustments to support the easy types. To make sure that you are able to define the backoffice confgurations for your easy types, configure the the easy type for backoffice in the following steps:
* Add the following property in `easy.properies` for your type:
    ```
    <FULLY QUALIFIED NAME of YOUR Easy Type's MODEL Class>.canHandle=true
    ```
* Configure the backoffice configurations for your easy type as explained at [Easy Backoffice Configuration](/docs/easy_backoffice_configuration.md)

## Examples
Please refer to the [easy extension samples](https://github.tools.sap/cx-boosters/easy-extension-samples/tree/main/easytype)

#
>__Important Notes__

While the easy types can be defined at run time, following points must be of the consideration while creating the easy types:
* Defining the dedicated database table for the easy type is not supported yet. This means the data for the easy types instances will store in the parent type's tables. For example: if the easy type is defined as the sub-type of `GenericItem` then it's data will store in the `genericitems` and `props` tables. Similarly, if the easy type is defined as the sub-type of `Product`, it's data will store in `products` and `productprops` tables.
* As the data of the easy type will store in the parent item's main and dump tables, this is recommended to define the easy types for the purpose of smalling small data sets and small number of reconds only. For any comples type and large amount of data storage, define the your type using `items.xml`.
* Definition of dedicated tables for easy types may be supported in future releases. Please keep watching the release notes for the new features.
