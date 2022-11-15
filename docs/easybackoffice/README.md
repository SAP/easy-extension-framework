# Easy Backoffice Configurations

## Description
This document describes the process of configuring the backoffice using an easy extension

## Adding Backoffice Confgurations in an Easy Extension
Add the backoffice configurations in the easy extension using the following steps:
* Create a new easy extension or utilize any existing easy extension for the configuration
* Create a directory as `backoffice` in the easy extension's root directory. 
* Create a backoffice configuration file in the `backoffice` directory with the naming convension as `xxxx-backoffice-config.xml`
* Add the backoffice configuration to the backoffice configuration file the same way as it's done in the regular backoffice configurations

## Adding Backoffice Labels in an easy extension
There are need to configure some backoffice labels for the backoffice configurations. This can be achieved via easy extension as well. Add the backoffice labels via an easy extension using the following steps:
* In your eay extension, create a directory as `backoffice` in the easy extension's root directory. 
* Create a directory as `labels` inside the `backoffice` directory.
* Create the files `labels.properties` and `labels_<LANGUAGE_ISO_CODE>.properties`
* Add the backoffice labels in the property files for the languages of your needs.

# Examples
Please refer to the [easy extension samples](https://github.tools.sap/cx-boosters/easy-extension-samples/tree/main/easybackofficedemo)

#
>__Important Notes__
* Only backoffice cockpit configurations and labels are supported currently via easy extensions.
* The widgets configurations are not yet supported via easy extensions.
* Widget configurations may be supported in a future release of easy framework. Please keep watching the release notes of specific release to get the information about the new features or fixed issues.
