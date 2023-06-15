# Easy Itemtypes
An easy item type is a runtime item type that is defined and configured using easy extension framework. This is configured in easy types manifest.

This document describes:
1. [Process to Define the easy item type definition in the manifest `easytypes.json`](#defining-an-easy-item-type)
    - [New easy item type](#example-definition-for-a-new-easy-item-type)  
    - [Extending an exisiting item type in an easy item type](#example-definition-of-extending-an-existing-item-type-in-eas-item-type)
    - [Adding an attribute to an existing item type](#example-definition-of-adding-attributes-to-an-existing-item-type-using-easy-item-type)
2. [Process to Define the model class for the easy item type](#defining-the-model-class-for-an-easy-item-type)
    - [New easy item type](#example-definition-of-groovy-model-class-of-a-new-easy-item-type)
    - [Extending an exisiting easy item type or adding an attribute to an existing item type](#example-definition-of-groovy-model-class-extending-model-class-of-an-existing-item-type-in-easy-item-type-or-adding-attributes-to-an-existing-item-type-using-easy-item-type)
3. [Implementing the Attribute Handler for a dynamic attribute defined in easy item](#implementing-the-attribute-handler-for-a-dynamic-attribute-defined-in-easy-item)
4. [Process to Define the property to map the model class with an easy item type](#define-the-property-to-map-the-model-class-with-an-easy-item-type)
5. [Using easy item types in groovy classes](#using-easy-item-type-in-groovy-classes)
6. [Limitations with Easy Item types](#limitations-with-easy-item-types)

## Defining an easy item type
An easy item type definition can be created in `easytypes.json` manifest file. The manifest allows to define the following for an easy item type:

- Code of the easy item type
- Localized name of easy item type
- Super type of the easy item type
- Deployment information for easy item type
    -  Deployment table name
    - Deployment type code
    - Props table name
- Attributes for easy item type
    - Qualifier of the attribute
    - Localized name of the attribute
    - Persistence information of the attribute
        - Type of persistence
            - `property` for the database persistence
            - `dynamic` for the dynamic attribute
        - Name of the `column` for data base persistence (`property`)
        - Bean reference for `dynamic` attribute's `attributeHandler`
    - Attribute modifiers


### Example definition for a new easy item type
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
                    }
                ]
            }
        ]
    }
```

### Example definition of extending an existing item type in easy item type
```json
{
        "itemtypes" : [
            {
                "code" : "ExtendedCustomer",
                "name" : [
                        {
                        "lang" : "en",
                        "value" : "Extended Customer"
                        }
                    ],
                "superType" : "Customer",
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

### Example definition of adding attributes to an existing item type using easy item type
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

## Defining the model class for an easy item type
The definition for the model class for an easy item type can be created by defining a `Groovy` class. Following considerations are important while defining a `Groovy` Model class:

- Extend your `Groovy` model class with the parent item type's model class
- Create constants `_TYPECODE` for the easy item type having it's value as the `Code` of easy item type
- Create constants for the attributes defined in easy item type
- Define a default constructor for your item making a `super()` call to call super class's default constructor
- Defined a perameterized constructor with parameter as `ItemModelContext` to call super class's perameterized constructor accesting the `ItemModelContext` as parameter. For example: `super(context)`

### Example definition of `Groovy` model class of a new easy item type
```groovy
    package com.sap.cx.boosters.easy.extension.easytype.model

    import de.hybris.bootstrap.annotations.Accessor
    import de.hybris.platform.core.model.ItemModel
    import de.hybris.platform.servicelayer.model.ItemModelContext

    class EasyItemModel extends ItemModel{
        public static final String _TYPECODE = "EasyItem"
        public static final String CODE = "code"
        public static final String NAME = "name"
        public static final String DESCRIPTION = "description"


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

    }
```

### Example definition of `Groovy` model class extending model class of an existing item type in easy item type ***`OR`*** adding attributes to an existing item type using easy item type
```groovy
    package com.sap.cx.boosters.easy.extension.easytype.model

    import de.hybris.bootstrap.annotations.Accessor
    import de.hybris.platform.core.model.user.CustomerModel
    import de.hybris.platform.servicelayer.model.ItemModelContext

    class ExtendedCustomerModel extends CustomerModel{
        static final String TESTATTRIBUTE = "testAttribute";

        ExtendedCustomerModel(){
            super()
        }

        ExtendedCustomerModel(final ItemModelContext ctx)
        {
            super(ctx)
        }


        @Accessor(qualifier = TESTATTRIBUTE, type = Accessor.Type.GETTER)
        String getTestAttribute()
        {
            return getPersistenceContext().getPropertyValue(TESTATTRIBUTE);
        }

        @Accessor(qualifier = TESTATTRIBUTE, type = Accessor.Type.SETTER)
        void setTestAttribute(final String value)
        {
            getPersistenceContext().setPropertyValue(TESTATTRIBUTE, value);
        }

    }   
```

## Implementing the Attribute Handler for a dynamic attribute defined in easy item
When defining the easy item type with a dynamic attribute, the dynamic attribute requires a spring bean registered for the attribute handler. The attribute handler in an easy type can be implemented in four steps as:
1. Define the dynamic attribute in easy item type definition as:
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
                        "qualifier" : "dynamicProperty",
                        "type" : "java.lang.String",
                        "name" : [
                            {
                            "lang" : "en",
                            "value" : "DynamicProperty"
                            }
                        ],
                        "persistence" : {
                            "type" : "dynamic",
                            "attributeHandler" : "dynamicPropertyAttributeHandler"
                        },
                        "modifiers" : {
                            "write" : "false"
                        }
                        }
                    ]
                }
            ]
        }
    ```
2. Implement model class with getter for `dynamicProperty` (no setter as there is `write="false"` modifier for `dynamicProperty`)
    ```groovy
        package com.sap.cx.boosters.easy.extension.easytype.model

        import de.hybris.bootstrap.annotations.Accessor
        import de.hybris.platform.core.model.ItemModel
        import de.hybris.platform.servicelayer.model.ItemModelContext

        class EasyItemModel extends ItemModel{
            public static final String _TYPECODE = "EasyItem"
            public static final String CODE = "code"
            public static final String NAME = "name"
            public static final String DESCRIPTION = "description"
            public static final String DYNAMICPROPERTY = "dynamicProperty"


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

            @Accessor(qualifier = DYNAMICPROPERTY, type = Accessor.Type.GETTER)
            String getDynamicProperty()
            {
                return getPersistenceContext().getPropertyValue(DYNAMICPROPERTY)
            }
        }
    ```

3. Implement the attribute handler 

    ```groovy
        package com.sap.cx.boosters.easy.easytype.attributehandler


        import package com.sap.cx.boosters.easy.extension.easytype.model.EasyTypeModel
        import de.hybris.platform.servicelayer.model.attribute.AbstractDynamicAttributeHandler
        import java.util.Date

        class DynamicPropertyAttributeHandler extends AbstractDynamicAttributeHandler{


            @Override
            def get(def model) {
                def code = model.code
                def dynamicValue = code + new Date()
                return dynamicValue
            }
        }

    ```
4. Register bean for attribute handler in `EasyBeans.groovy`
    ```groovy
        import de.hybris.platform.core.Registry
        import org.slf4j.LoggerFactory

        LOG = LoggerFactory.getLogger("easy-attribute-handler-sample")

        def applicationName = spring.getApplicationName()
        LOG.info("Registering Spring beans for ${applicationName}...")

        def beanFactory = (DefaultListableBeanFactory) Registry.getCoreApplicationContext().getBeanFactory()
        def reader = new GroovyBeanDefinitionReader(beanFactory)
        reader.beans {
            dynamicPropertyAttributeHandler(com.sap.cx.boosters.easy.easytype.attributehandler.DynamicPropertyAttributeHandler){}
        }
        LOG.info("Registered beans for ${applicationName}")
    ```

## Define the property to map the model class with an easy item type

* if your model classes are not defined in the package `com.sap.cx.boosters.easy.extension.easytype`, then add the following property to `easy.properties`. This informs the easy extension framework to load the model classes from the package where you defined the model classes.
    ```properties
        easyextension.<easy extension id>.easy.type.base.models.package=<Root package of model classes>
        # For example
        # easyextension.easytype.easy.type.base.models.package=com.sap.cx.boosters.easy.extension.easytype
    ```

* To inform the model class of an easy item type to the easy extensibility framework, add the following property to `easy.properties`

    ```properties
    easytype.<Code of the Easy item type>.modelClass = <Fully qualified name of the model class>
    ```

### Example of the easy item type to model class mapping (New Easy Item Type)
```properties
easytype.EasyItem.modelClass=com.sap.cx.boosters.easy.extension.easytype.model.EasyItemModel
```

### Example of the easy item type to model class mapping (Extended Item Type using Easy Item Type)
```properties
easytype.ExtendedCustomer.modelClass=com.sap.cx.boosters.easy.extension.easytype.model.ExtendedCustomerModel
```

### Example of the item type to model class mapping (Addition of an attribute to an exisitng type using Easy Item Type)
```properties
easytype.Customer.modelClass=com.sap.cx.boosters.easy.extension.easytype.model.ExtendedCustomerModel
```

## Using easy item type in `Groovy` classes
While using the easy item types in the development of an easy extension the indirect referencing must be used to avoid any issues. Following are some of the examples:
### Creating a new instance of easy item type model
```groovy
def easyItem = modelService.create(EasyItemModel._TYPECODE)
easyItem.code = "12345"
easyItem.name = "My Easy Item"
modelService.save(easyItem)
```

### Setting property value
```groovy
easyItem.setCode("12345")
// OR
easyItem.code = "12345"
```

### Getting property value
```groovy
def value = easyItem.getCode()
// OR
def value = easyItem.code
```

### As method argument
```groovy
def printEasyItem(def easyItem){
    println(easyItem.code)
    println(easyItem.name)
}
```

### As method return value
```groovy
def getItemForCode(String code){
    def items = easyItemDao.findItems()
    null != items && items.size() > 0 ? items.get(0) : null
}
```

### Querying using flexible search
```groovy
def findItemByCode(String code){
    def query = "SELECT {PK} FROM {EasyItem} WHERE {code}=?itemCode"
    def searchResults = flexibleSearchService.search(query, [itemCode:code])
    searchResults.getCount() >0 ? searchResults.getResult().get(0) : null
}
```

### Using standard model class to get/set value of attribute defined via easy type
```java
CustomerModel customer = (Customer) userService.getCurrentUser();
String attributeValue = modelService.getAttributeValue(customer, "testAttribute");
String newAttributeValue = "new " + attributeValue;
modelService.setAttributeValue(customer, "testAttribute", newAttributeValue);
```

## Limitations with Easy Item Types
While the Easy item types can be defined at runtime, following points must be of the consideration while creating the Easy item types:

- Cleanup of the Easy types is not supported as part of uninstall process for an easy extension.
- The direct referencing of `Groovy` model classes doesn't work. Related issues [[#172](#https://github.tools.sap/cx-boosters/easy-extensibility-framework/issues/172)]
- The new attributes atted via easy item type are not available with existing model classes. [Use approach explained here](#using-standard-model-class-to-getset-value-of-attribute-defined-via-easy-type)

## References
- [Easy Extension Framework](../../README.md)
- [Easy Types](./README.md)
- [Easy Types Manifest](./README.md#the-easy-type-manifest)