# Easy Item Types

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
        - Name of the `column` for database persistence (`property`)
        - Bean reference for `dynamic` attribute's `attributeHandler`
    - Attribute modifiers (required for every attribute)
        - `unique`: whether the attribute value is unique across all instances
        - `initial`: whether the attribute can only be set once (at creation)
        - `optional`: whether the attribute value can be `null`
        - `write`: whether the attribute value can be changed after creation
        - `partof`: whether the item owning this attribute is a part of the referenced item


### Example definition for a new easy item type
```JSON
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
      "modelClassName": "EasyItemModel",
      "deployment" : {
        "table" : "easyitems",
        "typecode" : "25000"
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
          "typeClass": "java.util.Map",
          "typeClassArguments": ["java.lang.String", "java.lang.String"],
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
```

### Example definition of extending an existing item type in easy item type
```JSON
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
                "modelClassName": "ExtendedCustomerModel",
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
!!! note
    There is no need to define the model class for the existing item type as it is already defined in the commerce platform. The existing model class will be enhanced by adding new properties to it via using groovy metaclass.
```JSON
{
  "code": "Customer",
  "attributes": [
    {
      "qualifier": "testAttribute",
      "type": "java.lang.String",
      "name": [
        {
          "lang": "en",
          "value": "Test Attribute"
        }
      ],
      "persistence": {
        "type": "property",
        "column": "p_testattribute"
      },
      "modifiers": {
        "unique": "false",
        "initial": "false",
        "optional": "true",
        "write": "true",
        "partof": "false",
        "read": "true",
        "search": "false",
        "encrypted": "false"
      }
    }
  ]
}
```

The items of all subtypes get the attribute too. Its column is added to the table of the type and to the tables of its subtypes, so you can also extend an abstract type such as `AbstractOrderEntry`.

## Defining database indexes
An item type can have indexes, as in an `items.xml` file. An index makes a search faster. A unique index also ensures that two items never have the same values, even if two nodes save them at the same moment. The modifier `"unique": "true"` of an attribute is only checked by SAP Commerce before it saves, so it can't ensure that.

```JSON
{
  "code": "EasyItem",
  "attributes": [ ... ],
  "indexes": [
    {
      "name": "easyItemCodeIdx",
      "unique": "true",
      "keys": [ { "attribute": "code" } ]
    },
    {
      "name": "easyItemOwnerDateIdx",
      "keys": [ { "attribute": "ownerId" }, { "attribute": "createdDate" } ]
    }
  ]
}
```

- **name**: the name of the index. The type code is added, as SAP Commerce does it, for example `easyItemCodeIdx_25000`.
- **unique**: optional, `false` if it is missing.
- **keys**: the attributes, in the order of the index.

Indexes also work for an existing type such as `Order`, for its own attributes and for the ones that your extension adds. They are created when the extension is installed. If a new version of the extension has a new index, it is created when that version is installed.

Consider the following:

- The keys of a unique index should have the modifier `"optional": "false"`. SQL Server, which SAP Commerce Cloud can use, allows only one item without a value. Other databases allow many.
- If there are already duplicates, a unique index can't be created. Then the installation fails, and the message says how many values exist more than once. Remove them and install the extension again.
- A localized or dynamic attribute can't be a key.
- An existing index is never changed or dropped. If you change its keys, give it a new name.
- The index of a type that has no table of its own, such as a subtype of `Product`, applies to the whole table.
- The database can block changes of a table while it creates an index. For a large table, install the extension when there is little traffic.
- A system update of SAP Commerce can drop indexes that are not in an `items.xml` file. They are created again when the extension is loaded at the next start.

## Defining the model class for an easy item type
> If you are using the `easy-gradle-plugin` the model classes can be auto generated by executing the following gradle task inside the easy extension directory:
> 
> `gradle easy-class-gen`
> 
> This will automatically generate the model or enum classes for defined item types, and enum types in your easy extension.

Alternatively, The definition for the model class for an easy item type can be created by defining a `Groovy` class. Following considerations are important while defining a `Groovy` Model class:

- The `Groovy` model class must be created inside the `gensrc/main/groovy` directory and inside the package `<GROUP ID of your extension>/models`
- Extend your `Groovy` model class with the parent item type's model class
- Create constants `_TYPECODE` for the easy item type having its value as the `Code` of easy item type
- Create constants for the attributes defined in easy item type
- Define a default constructor for your item making a `super()` call to call super class's default constructor
- Defined a parameterized constructor with parameter as `ItemModelContext` to call super class's parameterized constructor accessing the `ItemModelContext` as parameter. For example: `super(context)`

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

> Alternatively, you can use the [Easy Gradle Plugin](../../developer-guide/easy-gradle-plugin.md) to generate the model class.

## Implementing the Attribute Handler for a dynamic attribute defined in easy item
When defining the easy item type with a dynamic attribute, the dynamic attribute requires a spring bean registered for the attribute handler. The attribute handler in an easy type can be implemented in four steps as:
1. Define the dynamic attribute in easy item type definition as:
    ```JSON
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
    ```Groovy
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
                return getPersistenceContext().getDynamicValue(this, DYNAMICPROPERTY)
            }
        }
    ```

> The getter of a dynamic attribute uses `getDynamicValue(this, ...)`, a setter uses `setDynamicValue(this, ..., value)`. `getPropertyValue` reads the database column, which a dynamic attribute does not have, so it always returns `null`. An attribute that you add to a type of SAP Commerce, for example `Order`, needs no model class: the framework writes these accessors.

> Alternatively, you can use the [Easy Gradle Plugin](../../developer-guide/easy-gradle-plugin.md) to generate the model class.

3. Implement the attribute handler

    ```Groovy
        package com.sap.cx.boosters.easy.easytype.attributehandler


        import com.sap.cx.boosters.easy.extension.easytype.model.EasyTypeModel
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
    ```Groovy
        import com.sap.cx.boosters.easy.easytype.attributehandler.DynamicPropertyAttributeHandler
        logger.info "[${extension.id}] registering Spring beans for core context"
        easyCoreBeans {
            dynamicPropertyAttributeHandler(DynamicPropertyAttributeHandler)
        }
        logger.info "[${extension.id}] registered Spring beans for core context"
    ```

### While the extension is not loaded
The handler is a bean of the easy extension, so it only exists in a server that has loaded the extension. In an Ant task, for example `ant updatesystem`, or if the extension could not be loaded at the start, a placeholder takes its place. Items of the type can be created, read and saved. Only reading or writing the dynamic attribute itself fails, and the message names the missing handler.

## Define the property to map the model class with an easy item type

* To inform the model class of an easy item type to the easy extensibility framework, add the following property to `easy.properties`

    ```Generic
    easytype.<Code of the Easy item type>.modelClass = <Fully qualified name of the model class>
    ```

### Example of the easy item type to model class mapping (New Easy Item Type)
```Generic
    easytype.EasyItem.modelClass=com.sap.cx.boosters.easy.extension.easytype.model.EasyItemModel
```

## Moving a type from an extension in Java

An easy extension can take over the types of an extension in Java, with all their items. Keep the code of the type, its table, its type code and the qualifiers of the attributes.

1. Stop the server, and remove the extension in Java from `localextensions.xml`.
2. Build, and start the server. Do **not** run a system update with the option to clean up the types, and no initialization.
3. Install the easy extension at once. Until then, the types have no classes, so do not let customers in.

The types then have the model classes of the easy extension.

## Using easy item type in `Groovy` classes
While using the easy item types in the development of an easy extension the direct referencing can be used like we use these in standard commerce extensions. Following are some of the examples:
### Creating a new instance of easy item type model
```Groovy
    EasyItemModel easyItem = modelService.create(EasyItemModel)
    easyItem.code = "12345"
    easyItem.name = "My Easy Item"
    modelService.save(easyItem)
```

### Setting property value
```Groovy
    easyItem.setCode("12345")
    // OR
    easyItem.code = "12345"
```

### Getting property value
```Groovy
    String value = easyItem.getCode()
    // OR
    String value = easyItem.code
```

### As method argument
```groovy
    def printEasyItem(EasyItemModel easyItem){
        println(easyItem.code)
        println(easyItem.name)
    }
```

### As method return value
```groovy
    EasyItemModel getItemForCode(String code){
        List<EasyItemModel> items = easyItemDao.findItems()
        return null != items && items.size() > 0 ? items.get(0) : null
    }
```

### Querying using flexible search
```groovy
    EasyItemModel findItemByCode(String code){
        def query = "SELECT {PK} FROM {EasyItem} WHERE {code}=?itemCode"
        EasyItemModel item = flexibleSearchService.searchUnique(query, [itemCode:code])
        return item
    }
```

### Using standard model class to get/set value of attribute defined via easy type
```java
    CustomerModel customer = (Customer) userService.getCurrentUser()
    String attributeValue = modelService.getAttributeValue(customer, "testAttribute")
    String newAttributeValue = "new " + attributeValue
    modelService.setAttributeValue(customer, "testAttribute", newAttributeValue)
```

## Limitations with Easy Item Types
While the Easy item types can be defined at runtime, following points must be of the consideration while creating the Easy item types:

- Cleanup of the Easy types is not supported as part of uninstall process for an easy extension. Only its dynamic attributes are removed, because their attribute handlers are gone with the extension.
- An update removes the dynamic attributes that the new version does not have any more, and uses the new attribute handler if it has changed. Persistent attributes stay.