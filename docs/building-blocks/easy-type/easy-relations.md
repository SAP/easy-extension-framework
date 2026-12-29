# Easy Relations

## Defining an easy relation
An easy relation definition can be created in `easytypes.json` manifest file. Easy relations support **many-to-many** cardinality only. The manifest allows to define the following for an easy relation:

- Code of the easy relation
- Localized name of easy relation
- Super type of the easy relation
- Deployment information (required for many-to-many relations)
    - Deployment table name
    - Deployment type code
    - Props table name
- The Source Element
    - Qualifier for the source element
    - Localized name for the source element
    - Type of the source element
    - cardinality of the source element.
    - Collection type of the source element

### Example definition for a new easy relation
```JSON
{
    "code" : "EasyItem2CustomerRel",
    "deployment" : {
        "table" : "easyitems2custrel",
        "typecode" : "25001"
    },
    "sourceElement" : {
        "qualifier" : "easyitems",
        "name" : [
            {
                "lang": "en",
                "value": "Easy Items"
            }
        ],
        "type" : "EasyItem",
        "cardinality": "many",
        "collectiontype": "set"
    },
    "targetElement" : {
        "qualifier" : "customers",
        "name" : [
            {
                "lang": "en",
                "value": "Customers"
            }
        ],
        "type" : "Customer",
        "cardinality" : "many",
        "collectiontype" : "set"
    }
}

```

### 1:m or n:1 relations
Easy types do not support 1:m or n:1 relations. To model these, define the foreign-key attribute directly on the item type at the "many" side, and add a dynamic attribute with an attribute handler on the "one" side to query the related items.

**Example — one Customer to many EasyItems:**

1. Add a `customer` attribute (FK) to `EasyItem` in `easytypes.json`:
```json
{
  "qualifier": "customer",
  "type": "Customer",
  "name": [{ "lang": "en", "value": "Customer" }],
  "persistence": { "type": "property", "column": "p_customer" },
  "modifiers": { "unique": "false", "initial": "false", "optional": "true", "write": "true", "partof": "false" }
}
```

2. Add a dynamic attribute `easyItems` to `Customer` in `easytypes.json`:
```json
{
  "qualifier": "easyItems",
  "type": "java.util.List",
  "name": [{ "lang": "en", "value": "Easy Items" }],
  "persistence": { "type": "dynamic", "attributeHandler": "customerEasyItemsAttributeHandler" },
  "modifiers": { "write": "false" }
}
```

3. Implement `customerEasyItemsAttributeHandler` in `EasyBeans.groovy` to query `{EasyItem}` where `{customer}` matches.

## Limitations with Easy Relations
While the Easy relations can be defined at runtime, following points must be of the consideration while creating the Easy relations:

- Cleanup of the Easy relations is not supported as part of uninstall process for an easy extension.
- Existing standard or easy relations cannot be modified.