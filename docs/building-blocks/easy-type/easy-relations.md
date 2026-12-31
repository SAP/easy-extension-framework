# Easy Relations

## Defining an easy relation
An easy relation definition can be created in `easytypes.json` manifest file. Easy relations can be **many-to-many** or **one-to-many**, see [One-to-many relations](#one-to-many-relations). The manifest allows to define the following for an easy relation:

- Code of the easy relation
- Localized name of easy relation
- Super type of the easy relation
- Deployment information (required for many-to-many relations, not allowed for one-to-many relations)
    - Deployment table name
    - Deployment type code
    - Props table name
- The Source Element
    - Qualifier for the source element
    - Localized name for the source element
    - Type of the source element
    - cardinality of the source element.
    - Collection type of the source element

### Example definition for a new many-to-many relation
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

## One-to-many relations

One item on one end, many on the other. It works as in `items.xml`: there is no table of its own, the items on the "many" end have a column with the key of the one item. So the relation needs no `deployment` and no type code. Give one element the cardinality `one` and the other one `many`. It does not matter which of them is the source.

As in `items.xml`, an element describes the attribute that the type of the **other** element gets.

### Example: a category and its easy items

```json
{
    "code": "Category2EasyItems",
    "sourceElement": {
        "qualifier": "category",
        "type": "Category",
        "cardinality": "one"
    },
    "targetElement": {
        "qualifier": "easyItems",
        "type": "EasyItem",
        "cardinality": "many",
        "collectiontype": "list",
        "ordered": "true",
        "modifiers": {
            "partof": "true"
        }
    }
}
```

`EasyItem` gets the attribute `category`, and `Category` gets the list `easyItems`. You can read and write both of them:

```groovy
item.category = category                  // comes last in category.easyItems
category.easyItems = [second, first]      // the list keeps this order
```

Search with the attribute on the "many" end:

```sql
SELECT {i.pk} FROM {EasyItem AS i JOIN Category AS c ON {i.category} = {c.pk}} WHERE {c.code} = ?code
```

### Settings of an element

| Setting | Default | Meaning |
|---|---|---|
| `qualifier`, `type`, `cardinality` | | Required on both ends |
| `name`, `description` | the qualifier | Localized texts of the attribute |
| `collectiontype` | `collection` | `collection`, `set` or `list`. Only on the "many" end |
| `ordered` | `false` | `true` keeps the order of the items. Only on the "many" end. The items get a hidden attribute for their position, `categoryPOS` in the example |
| `modifiers` | as in `items.xml` | `read`, `write`, `search`, `optional`, `removable`, `partof`, `initial`, `unique`. All that is not given has its default |
| `customProperties` | | `ordering.attribute` on the "one" end: sorts by this attribute of the items. `condition.query` on the "many" end: only the items that meet this condition of a flexible search are in the collection |

- With `partof` on the "many" end, the items belong to the one item. They are removed with it, and also when they are taken out of its collection.
- With `unique` on the "one" end, the attribute is a part of the key of an item, for example in ImpEx.
- An index on the foreign key makes the collection faster if there are many items. Define it in the `indexes` of the item type, with the qualifier of the relation as the `attribute`.

```json
"customProperties": {
    "condition.query": "{active} = 1"
}
```

An extension with a wrong relation is refused before anything is changed, and the message names the reason. These are not possible, as in `items.xml`: one-to-one, a localized one-to-many relation, a `deployment`, `navigable` with `false`, and `unique` on the "many" end.

### Model classes

A type of SAP Commerce gets the getter and the setter from the framework. If the one item is of a type with a model class in Groovy, the getter returns an `ItemModel`. In the model class of your own type, write them as for any other attribute:

```groovy
@Accessor(qualifier = "category", type = Accessor.Type.GETTER)
CategoryModel getCategory() {
    return getPersistenceContext().getPropertyValue("category")
}
```

### Update and uninstallation

- A new version can change a one-to-many relation. The items stay linked as long as the qualifier on the "one" end and the types stay the same.
- A relation that a new version does not have any more is removed. The same happens when the extension is uninstalled. If an installation fails, the relations of the installed version are back.
- The column stays in the database with its values. If the relation comes back, the items are linked again.

### From an attribute to a relation

Before the framework had one-to-many relations, this guide told to define an attribute for the foreign key and a dynamic attribute with a handler for the collection. To use a relation instead, remove both attributes from `itemtypes` in a new version and define the relation with the same qualifiers. The items stay linked, because the relation uses the column of the old attribute. This only works if the definition of the attribute has a `column`, as in the old guide. Without one, SAP Commerce keeps the values in another table, and the installation is refused. Then use another qualifier for the relation and copy the values.

## Limitations with Easy Relations

- An uninstallation does not remove many-to-many relations. Their type and their table stay.
- A many-to-many relation that exists can't be changed. `ordered` and `customProperties` have no effect on it.
- Relations of SAP Commerce can't be changed.
- If your shop uses direct persistence (`persistence.legacy.mode=false`), SAP Commerce uses its older persistence for types with a one-to-many relation of an easy extension, and for their sub types. It is the same as `legacyPersistence` in `items.xml`. All other types stay as they are.
