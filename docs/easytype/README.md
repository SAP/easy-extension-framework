# Easy Type
Easy type is the component of *Easy Extension Framework* that enables creating new types or enhancing existing types in SAP Commerce Cloud. This document describes the processes for creating or modifying following types at runtime:
* Easy Collection
* Easy Item Type
* Easy Enumerations
* Easy Map Types

## The Easy Type Manifest
An Easy extension contains the easy type in its manifest file named as `easytypes.json`. The structure of `easytypes.json` is inspired from the `items.xml` configuration file in SAP Commerce Cloud extension framework. The structure of `easytypes.json` is as decribed below:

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
An Easy item type created at runtime by defining the Easy item type in the easy type manifest (`easytypes.json`).

> :exclamation: It is not possible to remove an existing SAP Commerce Cloud Item type via *Easy Types*.

### Creating an Easy Item Type
Following are the steps to create a new Easy item type:
* Create a new Easy extension or use your existing Easy extension. For more info on Easy extensions, please refer to [Developer Guide](/docs/developer_guide.md)
*  Create the Easy item type definition in the Easy type manifest file `easytypes.json`. An example for the same is given below:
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
* Create the `Model` class implementation for your Easy item type in your Easy extention. An example for the same is given below:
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
* Add the following property in `easy.properties` to tell the base package where all model classes are defined.
```properties
    #easyextension.<Id of your easy extension as defined in easy.json>.easy.type.base.models.package=<Fully qualified name of your package>
    # For example
    easyextension.easytype.easy.type.base.models.package=com.sap.cx.boosters.easy.extension.easytype

```
* Add the following property in `easy.properties` to identify the model classs for the defined easytype.
```properties
    #easytype.<Code of your Easy Type>.modelClass=<Fully qualified name of your model class>
    # For example
    easytype.EasyItem.modelClass=com.sap.cx.boosters.easy.extension.easytype.model.EasyItemModel

```

### Adding an attribute at run time to an existing item type via Easy Type
> :exclamation: It is not possible to update the definitions of an existing attribute using Easy item types.

To add an attribute to an existing type:
* Create a new Easy extension or use your existing Easy extension. For more info on Easy extensions, please refer to [Developer Guide](/docs/developer_guide.md)
* Define an Easy type using the same `code` as the original item type and define the new attributes in it's definition in the Easy type descriptor `easytypes.json`. An example for the same is provided below:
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
* These attributes can be accessed for the existing types using the following methods of `modelService`
```java
// To Retrieve value of testAttribute
modelService.getAttributeValue(customeModel, "testAttribute");

// To set value of testAttribute
modelService.setAttributeValue(customerModel, "testAttribute", "Test Attribute Value");
```

## Easy Enumerations
Easy enumerations can be added using easy types. Also it is possible to add enumeration values to existing enumeration types.
> :exclamation: It is not possible to remove an existing SAP Commerce Cloud enumeration type or enumeration value via *Easy Types*.

### Creating an Easy Enumerations
Following are the steps to create a new easy enumeration:
* Create a new Easy Extension or use your existing easy extension. For more info on easy extensions, please refer to: [Developer Guide](/docs/developer_guide.md)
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
* Create the `Model` class implementation for your easy item type in your easy extention. An example for the same is given below:
```groovy
package com.sap.cx.boosters.easy.extension.easytype.enums

import de.hybris.platform.core.HybrisEnumValue

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap

class EasyEnum implements HybrisEnumValue
{
    public final static String _TYPECODE = "EasyEnum"
    public final static String SIMPLE_CLASSNAME = "EasyEnum"
    private static final ConcurrentMap<String, HybrisEnumValue> cache = new ConcurrentHashMap<String, HybrisEnumValue>()

    public static final EasyEnum TEST = valueOf("TEST")
    public static final EasyEnum TEST = valueOf("TEST")

    private final String code
    private final String codeLowerCase
    private static final long serialVersionUID = 0L

    private AuthMethodsEnum(final String code)
    {
        this.code = code.intern();
        this.codeLowerCase = this.code.toLowerCase().intern()
    }

    @Override
    String getType() {
        return SIMPLE_CLASSNAME
    }

    @Override
    String getCode() {
        return this.code
    }

    static EasyEnum valueOf(final String code)
    {
        final String key = code.toLowerCase();
        AuthMethodsEnum result = cache.get(key);
        if (result == null)
        {
            EasyEnum newValue = new EasyEnum(code)
            EasyEnum previous = cache.putIfAbsent(key, newValue)
            result = previous != null ? previous : newValue
        }
        return result;
    }

    @Override
    boolean equals(final Object obj)
    {
        try
        {
            final HybrisEnumValue enum2 = (HybrisEnumValue) obj

            return this.is(enum2) || (enum2 != null && !this.getClass().isEnum() && !enum2.getClass().isEnum() && this.getType().equalsIgnoreCase(enum2.getType()) && this.getCode().equalsIgnoreCase(enum2.getCode()))
        }
        catch (final ClassCastException e)
        {
            return false
        }
    }

    @Override
    int hashCode()
    {
        return this.codeLowerCase.hashCode()
    }

    @Override
    String toString()
    {
        return this.code.toString()
    }
}
```
* Add the following property in `easy.properties` to tell the base package where all model classes are defined.
```properties
    #easyextension.<Id of your easy extension as defined in easy.json>.easy.type.base.models.package=<Fully qualified name of your package>
    # For example
    easyextension.easytype.easy.type.base.models.package=com.sap.cx.boosters.easy.extension.easytype

```
* Add the following property in `easy.properties` to identify the enum classs for the defined easytype.
```properties
    #easytype.<Code of your Easy Type>.modelClass=<Fully qualified name of your enum class>
    # For example
    easytype.EasyItem.modelClass=com.sap.cx.boosters.easy.extension.easytype.enum.EasyEnum

```

## Adding an enumeration value to an existing enumerations type
Easy enumerations values can be added to exisitng enumerations using easy types. Following are the steps to add a new enumeration value to an existing enumeration type:
* Create a new Easy extension or use your existing Easy extension. For more info on Easy extensions, please refer to: [Developer Guide](/docs/developer_guide.md)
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
The Backoffice requires few adjustments to support the Easy types. To make sure that you are able to define the Backoffice configurations for your Easy types, configure the backoffice configurations for your Easy type as explained at [Easy Backoffice Configuration](/docs/easy_backoffice_configuration.md)

## Examples
Please refer to the [easy extension samples](https://github.tools.sap/cx-boosters/easy-extension-samples/tree/main/easytype)

## Limitations

While the easy types can be defined at runtime, following points must be of the consideration while creating the Easy types:
* Cleanup of the Easy types is not supported as part of uninstall process for an easy extension.
* When customizing an existing type, the model class of the existing itemtype may be replaced by a new one created on the easy extension and including the added attributes using the approach we've showed above for custom easy types. This procedure however will work only if the existing type has not any subtypes otherwise the model classes of the subtypes won't be able to see the added attributes since they'll still extends the old existing model class created through the build process
