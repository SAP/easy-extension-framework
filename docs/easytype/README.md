# Easy Type
Easy type is the component of *Easy Extensibility Framework*, that enables creating new types or enhancing existing types in SAP Commerce Cloud.  This document describes the processes for creating or modifying following types at runtime:
* Easy Collection
* Easy Item Type
* Easy Enumerations
* Easy Map Types

## The Easy Type Manifest
An easy extension contains the easy type in its manifest file named as `easytypes.json`. The structure of `easytypes.json` is inspired from the `items.xml` configuration file i SAP Commerce Cloud extension framework. The structure of `easytypes.json` is as decribed below:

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

## Easy Collection
An easy collection can be created at run time by defining the easy collection type in the easy type manifest (`easytypes.json`).

> :exclamation: It is not possible to modify or remove an existing SAP Commerce Cloud Collection type via *Easy Types*.

### Creating an Easy Collection
Following are the steps to create an easy collection:
* Create a new easy extension or use your existing easy extension. For more info on easy extensions, please refer to: [Developer Guide](/docs/developer_guide.md)
* Create the easy collection definition in the easy type manifest file `easytypes.json`. An example for the same is given below:

```json
        {
            "collectiontypes": [
                {
                "code" : "EasyEnumSet",
                "elementType" : "EasyEnum",
                "typeOfCollection" : "set",
                "name" : [
                    {
                    "lang" : "en",
                    "value" : "Easy Enums"
                    }
                ]
                }
            ]
        }
```

## Easy Item Type
An easy item type created at run time by defining the easy item type in the easy type manifest (`easytypes.json`).

> :exclamation: It is not possible to remove an existing SAP Commerce Cloud Item type via *Easy Types*.

### Creating an Easy Item Type
Following are the steps to create a new easy item type:
* Create a new easy extension or use your existing easy extension. For more info on easy extensions, please refer to: [Developer Guide](/docs/developer_guide.md)
*  Create the easy item type definition in the easy type manifest file `easytypes.json`. An example for the same is given below:
```json
    {
        "itemtypes" : [
            {
                "code" : "EasyItem",
                "name" : [
                    {
                    "lang" : "en",
                    "value" : "Easy Item"
                    }
                ],
                "autocreate" : "true",
                "generate": "true",
                "superType" : "GenericItem",
                "deployment" : {
                    "table" : "easyitems",
                    "typecode" : "25000",
                    "propstable" : "easyitemprops"
                },
                "attributes" : [
                    {
                    "qualifier" : "code",
                    "type" : "java.lang.String",
                    "name" : [
                        {
                        "lang" : "en",
                        "value" : "Code"
                        }
                    ],
                    "persistence" : {
                        "type" : "property",
                        "column" : "p_code"
                    },
                    "modifiers" : {
                        "unique" : "true",
                        "initial" : "true",
                        "optional" : "false",
                        "write" : "false",
                        "partof" : "false"
                    }
                    },
                    {
                    "qualifier" : "name",
                    "type" : "localized:java.lang.String",
                    "name" : [
                        {
                        "lang" : "en",
                        "value" : "Name"
                        }
                    ],
                    "persistence" : {
                        "type" : "property",
                        "column" : "p_name"
                    },
                    "modifiers" : {
                        "unique" : "false",
                        "initial" : "false",
                        "optional" : "true",
                        "write" : "true",
                        "partof" : "false"
                    }
                    },
                    {
                    "qualifier" : "description",
                    "type" : "localized:java.lang.String",
                    "name" : [
                        {
                        "lang" : "en",
                        "value" : "Description"
                        }
                    ],
                    "persistence" : {
                        "type" : "property",
                        "column" : "p_locprop"
                    },
                    "modifiers" : {
                        "unique" : "false",
                        "initial" : "false",
                        "optional" : "true",
                        "write" : "true",
                        "partof" : "false"
                    }
                    },
                    {
                    "qualifier" : "mapAttribute",
                    "type" : "TestEasyMap",
                    "name" : [
                        {
                        "lang" : "en",
                        "value" : "Map Attribute"
                        }
                    ],
                    "persistence" : {
                        "type" : "property",
                        "column" : "p_mapattribute"
                    },
                    "modifiers" : {
                        "unique" : "false",
                        "initial" : "false",
                        "optional" : "true",
                        "write" : "true",
                        "partof" : "false"
                    }
                    }
                ]
            }
        ]
    }
```
* Create the `Model` class implementation for your easy item type in your easy extention. An example for the same is given below:
```groovy
   package com.sap.cx.boosters.easy.extension.easytype.model

    import de.hybris.bootstrap.annotations.Accessor
    import de.hybris.platform.core.model.ItemModel
    import de.hybris.platform.servicelayer.model.ItemModelContext
    import java.util.Map

    class EasyItemModel extends ItemModel{
        public static final String _TYPECODE = "EasyItem"
        public static final String CODE = "code"
        public static final String NAME = "name"
        public static final String DESCRIPTION = "description"
        public static final String MAPATTRIBUTE = "mapAttribute"


        EasyItemModel(){
            super()
        }

        EasyItemModel(final ItemModelContext ctx)
        {
            super(ctx)
        }

        @Accessor(qualifier = CODE, type = Accessor.Type.GETTER)
        String getCode()
        {
            return getPersistenceContext().getPropertyValue(CODE)
        }

        @Accessor(qualifier = CODE, type = Accessor.Type.SETTER)
        void setCode(final String value)
        {
            getPersistenceContext().setPropertyValue(CODE, value)
        }


        @Accessor(qualifier = NAME, type = Accessor.Type.GETTER)
        String getName()
        {
            return getName(null)
        }

        @Accessor(qualifier = NAME, type = Accessor.Type.GETTER)
        String getName(final Locale loc)
        {
            return getPersistenceContext().getLocalizedValue(NAME, loc)
        }

        @Accessor(qualifier = NAME, type = Accessor.Type.SETTER)
        void setName(final String value)
        {
            setName(value, null)
        }

        @Accessor(qualifier = NAME, type = Accessor.Type.SETTER)
        void setName(final String value, final Locale loc)
        {
            getPersistenceContext().setLocalizedValue(NAME, loc, value)
        }

        @Accessor(qualifier = DESCRIPTION, type = Accessor.Type.GETTER)
        String getDescription()
        {
            return getDescription(null)
        }

        @Accessor(qualifier = DESCRIPTION, type = Accessor.Type.GETTER)
        String getDescription(final Locale loc)
        {
            return getPersistenceContext().getLocalizedValue(DESCRIPTION, loc)
        }

        @Accessor(qualifier = DESCRIPTION, type = Accessor.Type.SETTER)
        void setDescription(final String value)
        {
            setDescription(value, null)
        }

        @Accessor(qualifier = DESCRIPTION, type = Accessor.Type.SETTER)
        void setDescription(final String value, final Locale loc)
        {
            getPersistenceContext().setLocalizedValue(DESCRIPTION, loc, value)
        }

        @Accessor(qualifier = MAPATTRIBUTE, type = Accessor.Type.GETTER)
        Map<String, String> getMapAttribute()
        {
            return getPersistenceContext().getPropertyValue(MAPATTRIBUTE)
        }

        @Accessor(qualifier = MAPATTRIBUTE, type = Accessor.Type.SETTER)
        void setMapAttribute(final Map<String, String> value)
        {
            getPersistenceContext().setPropertyValue(MAPATTRIBUTE, value)
        }

    }
```
* Add the import statement for your `model` class in the init script of your easy extension i.e. `Init.groovy`.
* Register the `ItemModelConverter` for your `type` and `model` class.
* Register your `model` class to `easyTypesRegistry`. An example for the same is provided below:
```groovy
    import com.sap.cx.boosters.easy.extension.easytype.model.EasyItemModel
    def defaultConverterRegistry =spring.getBean("defaultConverterRegistry")

    LOG.info("Registering model converter for EasyItem ")

    defaultConverterRegistry.registerModelConverter("EasyItem", EasyItemModel.class, null)

    LOG.info("Registered model converter for EasyItem ")

    def easyTypesRegistry = spring.getBean("easyTypesRegistry")

    easyTypesRegistry.registerClass("com.sap.cx.boosters.easy.extension.easytype.model.EasyItemModel", EasyItemModel.class);

```

### Adding an attribute at run time to an existing item type via Easy Type
> :exclamation: It is not possible to update the definitions of an existing attribute using easy item types.

To add an attribute to an existing type:
* Create a new easy extension or use your existing easy extension. For more info on easy extensions, please refer to: [Developer Guide](/docs/developer_guide.md)
* Define an Easy type using the same `code` as the original item type and define the new attributes in it's definition in the easy type descriptor `easytypes.json`. An example for the same is provided below:
```json
    {
        "itemtypes" : [
            {
                "code" : "Customer",
                "attributes" : [
                    {
                    "qualifier" : "testAttribute",
                    "type" : "java.lang.String",
                    "name" : [
                        {
                        "lang" : "en",
                        "value" : "Test Attribute"
                        }
                    ],
                    "persistence" : {
                        "type" : "property",
                        "column" : "p_testAttribute"
                    },
                    "modifiers" : {
                        "unique" : "false",
                        "initial" : "false",
                        "optional" : "true",
                        "write" : "true",
                        "partof" : "false"
                    }
                    }
                ]
            }
        ]
    }
```
* Define a new model class to extend the existing model class by adding accessors for the new attributes. An example is given below:
```groovy
    package com.sap.cx.boosters.easy.extension.easytype.model

    import de.hybris.bootstrap.annotations.Accessor
    import de.hybris.platform.core.model.user.CustomerModel
    import de.hybris.platform.servicelayer.model.ItemModelContext

    class EasyCustomerModel extends CustomerModel{
        
        public static final String TESTATTRIBUTE = "testAttribute"


        EasyCustomerModel(){
            super()
        }

        EasyCustomerModel(final ItemModelContext ctx)
        {
            super(ctx)
        }

        @Accessor(qualifier = TESTATTRIBUTE, type = Accessor.Type.GETTER)
        String getTestAttribute()
        {
            return getPersistenceContext().getPropertyValue(TESTATTRIBUTE)
        }

        @Accessor(qualifier = TESTATTRIBUTE, type = Accessor.Type.SETTER)
        void setTestAttribute(final String value)
        {
            getPersistenceContext().setPropertyValue(TESTATTRIBUTE, value)
        }

    }
```
* Add the import statement for your `model` class in the init script of your easy extension i.e. `Init.groovy`.
* Register the `ItemModelConverter` for your `type` and `model` class.
* Register your `model` class to `easyTypesRegistry`. An example for the same is provided below:
```groovy
    import com.sap.cx.boosters.easy.extension.easytype.model.EasyCustomerModel
    def defaultConverterRegistry =spring.getBean("defaultConverterRegistry")

    LOG.info("Re-Registering model converter for Customer ")

    defaultConverterRegistry.registerModelConverter("Customer", EasyCustomerModel.class, null)

    LOG.info("Registered model converter for Customer ")

    def easyTypesRegistry = spring.getBean("easyTypesRegistry")

    easyTypesRegistry.registerClass("com.sap.cx.boosters.easy.extension.easytype.model.EasyCustomerModel", EasyCustomerModel.class);

```

## Easy Enumerations
Easy enumerations can be added using easy types. Also it is possible to add enumeration values to existing enumeration types.
> :exclamation: It is not possible to remove an existing SAP Commerce Cloud enumeration type or enumeration value via *Easy Types*.

### Creating an Easy Enumerations
Following are the steps to create a new easy enumeration:
* Create a new easy extension or use your existing easy extension. For more info on easy extensions, please refer to: [Developer Guide](/docs/developer_guide.md)
* Define an Easy enumeration type in the easy type descriptor `easytypes.json`. An example for the same is provided below:

```json
    {
        "enumtypes" : [
            {
                "code" : "EasyEnum",
                "name" : [
                    {
                        "lang" : "en",
                        "value" : "Easy Enum"
                    }
                ],
                "values" : [
                    {
                        "code" : "TEST",
                        "name" : [
                            {
                                "lang" : "en",
                                "value" : "Test"
                            }
                        ]
                    },
                    {
                        "code" : "LIVE",
                        "name" : [
                            {
                                "lang" : "en",
                                "value" : "Live"
                            }
                        ]
                    }
                ]
            }
        ]
    }
```

## Adding an enumeration value to an existing enumerations type
Easy enumerations values can be added to exisitng enumerations using easy types. Following are the steps to add a new enumeration value to an existing enumeration type:
* Create a new easy extension or use your existing easy extension. For more info on easy extensions, please refer to: [Developer Guide](/docs/developer_guide.md)
* Define an Easy enumeration type in the easy type descriptor `easytypes.json`. An example for the same is provided below:

```json
    {
        "enumtypes" : [
            {
                "code" : "ApprovalStatus",
                "values" : [
                    {
                        "code" : "delisted",
                        "name" : [
                            {
                                "lang" : "en",
                                "value" : "Delisted"
                            }
                        ]
                    }
                ]
            }
        ]
    }
```

## Easy Map Types
Easy map types can be added using easy types.
> :exclamation: It is not possible to remove an existing SAP Commerce Cloud map type via *Easy Types*.

### Creating an Easy Map Type
Following are the steps to create a new easy map type:
* Create a new easy extension or use your existing easy extension. For more info on easy extensions, please refer to: [Developer Guide](/docs/developer_guide.md)
* Define an Easy map type in the easy type descriptor `easytypes.json`. An example for the same is provided below:

```json
    {
        "maptypes":[
            {
                "code": "TestEasyMap",
                "name" : [
                    {
                        "lang" : "en",
                        "value" : "Test Easy Map"
                    }
                ],
                "argumentType" : "java.lang.String",
                "returntype" :"java.lang.String"
            }
        ]
    }
```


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
* Cleanup of the Easy types is not supported as part of uninstall process for an easy extension.

#
>__Known Issues__
* `modelService.getAttribute(qualifier)` and `modelService.setAttribute(qualifier, value)` methods are not supported for new attributes of existing item types if if the model classes for such item types are not re-defined in easy extension.