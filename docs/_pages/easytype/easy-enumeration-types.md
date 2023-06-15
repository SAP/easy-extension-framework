# Easy Enumerations Types
An enumeration can be created at runtime by defining the enumeration type in the Easy type manifest file `easytypes.json`.

This document describes:
1. [Process to Define the easy enumeration type definition in the manifest `easytypes.json`](#defining-an-easy-enumeration-type)
2. [Using an easy enumeration type in an easy item type](#using-an-easy-enumeration-type-in-an-easy-item-type)
3. [Adding an enumeration value to an existing enumeration type using easy enumeration type](#adding-an-enumeration-value-to-an-existing-enumeration-type)
4. [Defining the model class for an item having an attribute of easy enumeration type](#defining-the-enum-class-for-an-easy-enumeration-type)
5. [Defining the model class for an easy item type having an easy enumeration typed attribute](#defining-the-model-class-for-an-item-having-an-attribute-of-easy-enumeration-type)
6. [Define the property to map the enum class with an easy enumeration type](#define-the-property-to-map-the-enum-class-with-an-easy-enumeration-type)
7. [Using easy enumerations in `Groovy` classes](#using-easy-enumerations-in-groovy-classes)
8. [Limitations with Easy Enumeration types](#limitations-with-easy-enumeration-types)


## Defining an easy enumeration type
An easy enumeration type definition can be created in `easytypes.json` manifest file. The manifest allows to define the following for an easy enumeration type:

- Code of the easy enumeration type.
- Localized name of easy enumeration type
- Enumeration Values for easy enumeration type
    - Code of the enumeration value
    - Localized name of the enumeration value

_For example:_ The easy enumeration type _EasyUsageEnum_ defined below is an easy enumeration type having enumeration values as _TEST_ and _LIVE_.

```json
    {
        "enumtypes" : [
            {
                "code" : "EasyUsageEnum",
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

## Using an easy enumeration type in an easy item type
While defining the easy item type definition for the easy item type, the attribute (of type easy enumeration type) definition must use the code of the easy enumeration type as the type of the attribute.

_For example:_ the blow definition defines a new easy item type _EasyItem_ and an attribute as _usage_ of type as _EasyUsageEnum_ easy enumeration type. This means that the _EasyItem_ item holds either the value as _TEST_ or _LIVE_ in the attribute _usage_ as defined in the easy enumeration type _EasyUsageEnum_.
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
                    "qualifier" : "usage",
                    "type" : "EasyUsageEnum",
                    "name" : [
                        {
                        "lang" : "en",
                        "value" : "Usage"
                        }
                    ],
                    "persistence" : {
                        "type" : "property",
                        "column" : "p_usage"
                    }
                    }
                ]
            }
        ]
    }
```
## Adding an enumeration value to an existing enumeration type
Enumerations values can be added to existing enumerations using easy types.

> :exclamation: There is no need to define an enumeration value to an existing enumeration type if the enumeration type is dynamic.

Following these steps to add a new enumeration value to an existing enumeration type:
* Define an enumeration type in the Easy type descriptor `easytypes.json`. An example for the same is provided below:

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

## Defining the enum class for an easy enumeration type
The implementation for the enum class for an easy enumeration type can be created by defining a `Groovy` class. Following considerations are important while defining a `Groovy` enum class:

- For new easy enumerations types, Name of the class must be same as the `Code` of the easy enumeration type.
- Your `Groovy` class must implement `HybrisEnumValue` interface
- Create constants `_TYPECODE` for the easy item type having it's value as the `Code` of easy item type
- Create constants `SIMPLE_CLASSNAME` for the easy item type having it's value as the `Code` of easy item type
- Create a cache to hold the enumeration values for the keys.
- Create constants for the enumeration values defined in easy enumeration type
- Create the properties `code` and `codeLowercase` of type `String`
- Defined a perameterized constructor with parameter as `String` to create an instance by the enumeration value `code`. The constructor must set the `code` parameter to `code` property and it's lowercase value to `codeLowerCase` property.
- Implement the `getType()` method to return the `SIMPLE_CLASSNAME` constant value.
- Implement the `getCode()` method to return the `code` property value.
- Define static methos `valueOf(String)` to convert the value from a `String` to an enumeration value.
- Implement the `equals()`, `hashcode()` and `toString()` methods.

_For example:_ Below is the implementation of the enum class for the easy enumeration type `EasyUsageEnum`

```groovy
package com.sap.cx.boosters.easy.extension.easytype.enums

import de.hybris.platform.core.HybrisEnumValue

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap

class EasyUsageEnum implements HybrisEnumValue
{
    public final static String _TYPECODE = "EasyUsageEnum"
    public final static String SIMPLE_CLASSNAME = "EasyUsageEnum"
    private static final ConcurrentMap<String, EasyUsageEnum> cache = new ConcurrentHashMap<String, EasyUsageEnum>()

    public static final EasyUsageEnum TEST = valueOf("TEST")
    public static final EasyUsageEnum LIVE = valueOf("LIVE")

    private final String code
    private final String codeLowerCase
    private static final long serialVersionUID = 0L

    private EasyUsageEnum(final String code)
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

    static EasyUsageEnum valueOf(final String code)
    {
        final String key = code.toLowerCase();
        EasyUsageEnum result = cache.get(key);
        if (result == null)
        {
            EasyUsageEnum newValue = new EasyUsageEnum(code)
            EasyUsageEnum previous = cache.putIfAbsent(key, newValue)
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

## Defining the model class for an item having an attribute of easy enumeration type
While defining the model class of an easy item type that has an attribute of type easy enumeration type, must ensure to define the gettter and setter of the attribute with return/argument type as then enum class for the easy enumeration type.

_For example:_ The model class definition below defined the getter and setter for the property usage having the return/argument types as `EasyUsageEnum`

```groovy
    package com.sap.cx.boosters.easy.extension.easytype.model

    import de.hybris.bootstrap.annotations.Accessor
    import de.hybris.platform.core.model.ItemModel
    import de.hybris.platform.servicelayer.model.ItemModelContext
    import com.sap.cx.boosters.easy.extension.easytype.enums.EasyUsageEnum

    class EasyItemModel extends ItemModel{
        public static final String _TYPECODE = "EasyItem"
        public static final String CODE = "code"
        public static final String NAME = "name"
        public static final String DESCRIPTION = "description"
        public static final String USAGE = "usage"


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
        
        @Accessor(qualifier = USAGE, type = Accessor.Type.GETTER)
        EasyUsageEnum getUsage()
        {
            return getPersistenceContext().getPropertyValue(USAGE)
        }

        @Accessor(qualifier = USAGE, type = Accessor.Type.SETTER)
        void setUsage(final EasyUsageEnum value)
        {
            getPersistenceContext().setPropertyValue(USAGE, value)
        }
    }  
```

## Define the property to map the enum class with an easy enumeration type

* if your model classes are not defined in the package `com.sap.cx.boosters.easy.extension.easytype`, then add the following property to `easy.properties`. This informs the easy extension framework to load the model classes from the package where you defined the model classes.
    ```properties
        easyextension.<easy extension id>.easy.type.base.models.package=<Root package of model/enum classes>
        # For example
        # easyextension.easytype.easy.type.base.models.package=com.sap.cx.boosters.easy.extension.easytype
    ```

* To inform the model class of an easy item type to the easy extensibility framework, add the following property to `easy.properties`

    ```properties
    easytype.<Code of the Easy enumeration type>.modelClass = <Fully qualified name of the enum class>
    ```

## Using easy enumerations in `Groovy` classes
While using the easy item types in the development of an easy extension the indirect referencing must be used to avoid any issues. Following are some of the examples:

### Getting enumeration value to for an easy enumeration type
```groovy
enumerationService.getEnumerationValue("EasyUsageEnum","TEST")
```

### Comparing easy enumeration typed attribute with easy enumeration value
```groovy
if(easyItem.getUsage() == enumerationService.getEnumerationValue("EasyUsageEnum", "TEST"))
```

### Getting property value
```groovy
def usage = easyItem.getUsage()
// OR
def usage = easyItem.usage
```

### As method argument
```groovy
def setUsage(def easyItem, def usage){
    easyItem.setUsage(usage)
    // OR
    easyItem.usage = usage
}
```

### As method return value
```groovy
def getUsage(def easyItem){
    easyItem.getUsage()
    // OR
    easyItem.usage
}
```

### Querying parameter in flexible search
```groovy
def findItemByCode(String usageCode){
    def usageEnumValue = enumerationService.getEnumerationValue("EasyUsageEnum","TEST")
    def query = "SELECT {PK} FROM {EasyItem} WHERE {usage}=?itemUsage"
    def searchResults = flexibleSearchService.search(query, [itemUsage:usageEnumValue])
    searchResults.getCount() >0 ? searchResults.getResult().get(0) : null
}
```

## Limitations with Easy Enumeration Types
While the Easy enumerations can be defined at runtime, following points must be of the consideration while creating the Easy enumerations types:
- Modification or Removal a enumerations type is not supported in *Easy Extension Framework*

## References
- [Easy Extension Framework](../../README.md)
- [Easy Types](./README.md)
- [Easy Types Manifest](./README.md#the-easy-type-manifest)