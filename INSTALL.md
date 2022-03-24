# Dev setup for Easy REST Backoffice extension

## Prerequisites

- Commerce Cloud

## Download extensions

1. Kindly download the following pre-requisites for setting up Easy REST PoC.

- [Easy REST](https://github.tools.sap/cx-boosters/easyrest/tree/master/easyrest)
- [Easy REST Backoffice](https://github.tools.sap/cx-boosters/easyrest/tree/master/easyrestbackoffice)
- [Easy REST Backoffice Facade](https://github.tools.sap/cx-boosters/easybackoffice/tree/main/easybackofficefacade)
- [Easy SPA Backoffice](https://github.tools.sap/cx-boosters/easybackoffice/tree/main/easyspabackoffice)

2. Add all the above folders into the `/hybris/bin/custom` folder within Commerce Cloud.

3. Add the following to the extension config file located at `/hybris/config/localextensions.xml`:

- `<extension name='easyrest' />`

- `<extension name='easyspabackoffice' />`

3. Move the modules folder available [here](https://github.tools.sap/cx-boosters/easybackoffice/tree/main/customize) into the `/hybris/config/customize` folder of Commerce Cloud.

4. Run inside `/hybris/bin/platform` the following commands:

```
ant customize

ant clean all

ant initialize -Dtenant=master

./hybrisserver.sh // for Mac or
./hybrisserver.bat // for Windows

```

# Documentation for Easy Backoffice SPA

- [Installation and setup](https://github.tools.sap/cx-boosters/easybackoffice_spa/blob/main/doc/INSTALL.md)
- [Easy REST & SPA Related Issues](https://github.tools.sap/cx-boosters/easybackoffice_spa/blob/main/doc/ISSUES.md)
- [Tutorial](https://github.tools.sap/cx-boosters/easybackoffice_spa/blob/main/doc/TUTORIAL.md)
