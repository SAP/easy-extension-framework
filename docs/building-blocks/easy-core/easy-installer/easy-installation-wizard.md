# Easy Installation Wizard

In `easy-installer-wizard.json`, you indicate the configuration of the wizard that is generated automatically.

## Configuration Schema

In the wizard definition file, there is one entry called `configurationSchema` to define the schema of the configuration.

The configuration schema should respect the [JSON schema specifications](https://json-schema.org/specification) v3 or v4.

Below is an example of `easy-installer-wizard.json`.


??? example "easy-installer-wizard.json"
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
          },
          "envType": {
            "type": "string",
            "enum": ["DEV", "STG", "PRD"],
            "options": {
              "enum_titles": ["Development", "Stage", "Production"]
            },
            "description": "This is your target environment"
          }
        }
      }
    }
    ```

We use the library [JSON Editor](https://github.com/json-editor/json-editor) to automatically generate the wizard `Configuration` tab based on the configuration schema.

Below is the outcome of the wizard Configuration tab based on the example above.

  ![HAC Installation Wizard](../../../assets/images/hac_installation_wizard.png)

## Required and stored values

- A property in the list `required` of its object must have a value. The wizard names each missing or wrong value and sends nothing before it is corrected.
- If the extension was installed before, the wizard starts with the stored values instead of the defaults. This is also so after it was uninstalled.
- A property with a secret, such as a password, needs `"format": "password"` or `"writeOnly": true`. Its stored value is never sent to the browser. The field is empty and says that a value is stored. Leave it empty to keep the value, or enter a new one. A secret in the rows of a list can't be kept. The wizard names it, and you enter it again.
- If the server refuses the installation, the wizard stays open with all reasons and with what you have entered.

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

??? example "easy-installer-wizard.json"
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

Only these placeholders are replaced, and only in the form `${name}`. All other text stays as it is, so you can use `$` and `\` as usual, for example in a `pattern`. Expressions are not evaluated.

The answers are checked against the same schema that the wizard shows, with the values of the placeholders.

## Easy Configuration Service

The service `easyConfigurationService` gives access to Easy configuration.

Below is an example.

??? example "Accessing Easy Configurations in Groovy"
    ```Groovy
    Map<String, Object> easyConfiguration = easyConfigurationService.getConfiguration();
    println "BaseURL: " + easyConfiguration.baseURL;
    ```

## Easy Configuration in ImpEx files

Easy configuration key/value pairs are automatically injected into Easy ImpEx headers with this format `$easy-config.<key>`.

They can be used in ImpEx files as below.

??? example "Accessing Easy Configurations in ImpEx"
    ```
    INSERT_UPDATE APIEndpoint    ;code[unique = true];apiBaseUrl;apiKey
    ;default;$easy-config.baseURL;$easy-config.apiKey
    ```

A value is one line in ImpEx. If it has line breaks, each one becomes a space. In Groovy, the value is as it was entered.