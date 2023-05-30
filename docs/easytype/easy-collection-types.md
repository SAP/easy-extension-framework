# Easy Collection Types
A collection can be created at runtime by defining the collection type in the Easy type manifest file `easytypes.json`.

This document describes:
1. [Process to Define the easy collection type definition in the manifest `easytypes.json`](#defining-an-easy-collection-type)
2. [Using an easy collection type in an easy item type](#using-an-easy-collection-type-in-an-easy-item-type)
4. [Defining the model class for an item having an attribute of easy collection type](#defining-the-model-class-for-an-item-having-an-attribute-of-easy-collection-type)
5. [Limitations with Easy Collection types](#limitations-with-easy-collection-types)


## Defining an easy collection type
An easy collection type definition can be created in `easytypes.json` manifest file. The manifest allows to define the following for an easy collection type:

- Code of the easy collection type
- Element type for the collection
- Type of collection (set / list)
- Localized name of easy collection type

_For example:_ the blow definition defines an easy collection type of type set and element type Customer. This means that an instance of this collection would represent a set of customers.
```json
        {
            "collectiontypes": [
                {
                "code" : "Customers",
                "elementType" : "Customer",
                "typeOfCollection" : "set",
                "name" : [
                    {
                    "lang" : "en",
                    "value" : "Set of Customers"
                    }
                ]
                }
            ]
        }
```

## Using an easy collection type in an easy item type
While defining the easy item type definition for the easy item type, the attribute (of type easy colelction type) definition must use the code of the easy collection type as the type of the attribute.

_For example:_ the blow definition defines an easy item type _CustomerRestriction_ that is extending Abstract restriction and an attribute as _customers_ of type as _Customers_ easy collection type. This means that the _CustomerRestriction_ item holds a set of customers in the attribute customers.

```json
    {
        "itemtypes" : [
            {
                "code" : "CustomerRestriction",
                "name" : [
                    {
                    "lang" : "en",
                    "value" : "CustomerRestriction"
                    }
                ],
                "superType" : "AbstractRestriction",
                "attributes" : [
                    {
                    "qualifier" : "customers",
                    "type" : "Customers",
                    "name" : [
                        {
                        "lang" : "en",
                        "value" : "Customers"
                        }
                    ],
                    "persistence" : {
                        "type" : "property",
                        "column" : "p_customers"
                    },
                    "modifiers" : {
                        "optional" : "false"
                    }
                    }
                ]
            }
        ]
    }
```
## Defining the model class for an item having an attribute of easy collection type
While defining the model class of an easy item type that has an attribute of type easy collection type, must ensure to define the gettter and setter of the attribute with return/argument type as defined in the easy collection type definition.

_For example:_ The model class definition below defined the getter and setter for the property customers having the return/argument types as `Set<CustomerModel>`

```groovy
    package com.sap.cx.boosters.easy.extension.easytype.model

    import de.hybris.bootstrap.annotations.Accessor
    import de.hybris.platform.cms2.model.restrictions.AbstractRestrictionModel
    import de.hybris.platform.core.model.user.CustomerModel
    import de.hybris.platform.servicelayer.model.ItemModelContext

    import java.util.Set;

    class CustomerRestrictionModel extends AbstractRestrictionModel{
        static final String CUSTOMERS = "customers";

        CustomerRestrictionModel(){
            super()
        }

        CustomerRestrictionModel(final ItemModelContext ctx)
        {
            super(ctx)
        }


        @Accessor(qualifier = CUSTOMERS, type = Accessor.Type.GETTER)
        Set<CustomerModel> getCustomers()
        {
            return getPersistenceContext().getPropertyValue(CUSTOMERS);
        }

        @Accessor(qualifier = CUSTOMERS, type = Accessor.Type.SETTER)
        void setCustomers(final Set<CustomerModel> value)
        {
            getPersistenceContext().setPropertyValue(CUSTOMERS, value);
        }

    }   
```

## Limitations with Easy Collection Types
While the Easy collection types can be defined at runtime, following points must be of the consideration while creating the Easy collection types:
- Modification or Removal a collection type is not supported in *Easy Extension Framework*

## References
- [Easy Extension Framework](../../README.md)
- [Easy Types](./README.md)
- [Easy Types Manifest](./README.md#the-easy-type-manifest)