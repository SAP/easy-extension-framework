# Easy Backoffice

This document describes the process of configuring the backoffice using an Easy extension.

## Adding Backoffice Configurations in an Easy Extension
Add the backoffice configurations in the Easy extension using the following steps:
* Create a new Easy extension or utilize any existing Easy extension for the configuration
* Create a directory `src/main/resources/backoffice` in the Easy extension.
* Create a backoffice configuration file in the `backoffice` directory with the naming convention as `xxxx-backoffice-config.xml`. This file is required even if the extension only adds labels.
* Add the backoffice configuration to the backoffice configuration file the same way as it's done in the regular backoffice configurations

The expected directory structure is:

```
src/
└── main/
    └── resources/
        └── backoffice/
            ├── <extension-id>-backoffice-config.xml
            └── labels/
                ├── labels.properties
                └── labels_<LANGUAGE_ISO_CODE>.properties
```

### Several extensions for the same page

Two extensions, or two files of one extension, can configure the same page, for example the list of products. The framework marks each entry with the extension and the file that it comes from:

* The entries of all extensions are kept, and the Backoffice merges them in the way that `merge-by` says.
* When an extension is installed again, its own entries are replaced. Entries that its file no longer has are removed.
* When an extension is uninstalled, the entries of the other extensions stay.

## Adding Backoffice Labels in an Easy Extension
You may need to configure backoffice labels for your backoffice configurations. This can also be done via an Easy Extension. Add backoffice labels using the following steps:
* In your Easy Extension, create a directory `src/main/resources/backoffice`.
* Create a directory `labels` inside the `backoffice` directory.
* Create the files `labels.properties` and `labels_<LANGUAGE_ISO_CODE>.properties`
* Add the backoffice labels in the property files for the languages of your needs.

!!! warning

* Only backoffice cockpit configurations and labels are supported currently via Easy extensions.
* The widgets configurations are not yet supported via Easy extensions.
* Widget configurations may be supported in a future release of Easy framework. Please keep watching the release notes of specific release to get the information about the new features or fixed issues.