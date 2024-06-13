# Easy Installation Wizard

In `easy-installer-wizard.json`, you indicate the configuration of the schema for the wizard.

## Configuration Schema

Below is an example.

```json
{
  "configurationSchema": {
    "type": "object",
    "title": "Options",
    "properties": {
      "baseURL": {
        "type": "string",
        "description": "This is your endpoint"
      },
      "apiKey": {
        "type": "string",
        "description": "This is your API key"
      },
      "timeout": {
        "type": "integer",
        "default": "52000",
        "description": "Timeout in ms"
      }
    }
  }
}
```

## Predefined providers

There are predefined providers that generates data dynamically from the system:
- productCatalogVersion
- classificationCatalogVersion
- contentCatalogVersion
- unit
- baseStore
- currency
- language
- website

Below is an example on how to use these providers.

```json
{
  "configurationSchema": {
    "type": "object",
    "title": "Options",
    "properties": {
      "productCatalogVersion": {
        "type": "string",
        "enum": ["${catalogIds}"],
        "options": {
          "enum_titles": ["${catalogNames}"]
        }
      },
      "classificationCatalogVersion": {
        "type": "string",
        "enum": [
          "${classificationCatalogIds}"
        ],
        "options": {
          "enum_titles": ["${classificationCatalogNames}"]
        }
      },
      "contentCatalogVersion": {
        "type": "string",
        "enum": ["${contentCatalogIds}"],
        "options": {
          "enum_titles": ["${contentCatalogNames}"]
        }
      },
      "unit": {
        "type": "string",
        "enum": ["${unitCodes}"],
        "options": {
          "enum_titles": ["${unitNames}"]
        }
      },
      "baseStore": {
        "type": "string",
        "enum": ["${baseStoreUids}"],
        "options": {
          "enum_titles": ["${baseStoreNames}"]
        }
      },
      "currency": {
        "type": "string",
        "enum": ["${currencyIsocodes}"],
        "options": {
          "enum_titles": ["${currencyNames}"]
        }
      },
      "language": {
        "type": "string",
        "enum": ["${languageIsocodes}"],
        "options": {
          "enum_titles": ["${languageNames}"]
        }
      },
      "website": {
        "type": "string",
        "enum": ["${websiteUids}"],
        "options": {
          "enum_titles": ["${websiteNames}"]
        }
      }
    }
  }
}
```