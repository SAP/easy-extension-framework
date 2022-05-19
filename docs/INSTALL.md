# Overview

There are two main components to Easy Backoffice:
- Easy Backoffice backend: This is a combination of SAP Commerce Backoffice with Easy Backoffice and Easy REST extensions to provide headless capabilities.
- Easy Backoffice frontend: A reference implementation of a single-page application (SPA) based on Angular that connects to the Headless backoffice. 

# Easy Backoffice backend installation

## Prerequisites

- SAP Commerce 21.05

## Download extensions

1. Download the following extensions:

- [Easy REST](https://github.tools.sap/cx-boosters/easyrest/tree/master/easyrest)
- [Easy Backoffice](https://github.tools.sap/cx-boosters/easybackoffice/tree/main/easyspabackoffice)
- [Easy Backoffice Facade](https://github.tools.sap/cx-boosters/easybackoffice/tree/main/easybackofficefacade)

2. Add all the above folders into the `/hybris/bin/custom` folder within Commerce Cloud.

3. Add the following to the extension config file located at `/hybris/config/localextensions.xml`:

```
<extension name='easyrest' />
<extension name='easyspabackoffice' />
```

4. Move the modules folder available [here](https://github.tools.sap/cx-boosters/easybackoffice/tree/main/customize) into the `/hybris/config/customize` folder of Commerce Cloud. More details on security and authentication can be found [here](./BACKOFFICE_AUTH.md).

5. Run inside `/hybris/bin/platform` the following commands:

```
ant customize

ant clean all

ant initialize -Dtenant=master

./hybrisserver.sh // for Mac or
./hybrisserver.bat // for Windows

```

# Easy Backoffice frontend installation

There is a dedicated repo for Easy Backoffice SPA. The installation for this Angular-based frontend can be found here: [Installation and setup](https://github.tools.sap/cx-boosters/easybackoffice_spa/blob/main/doc/INSTALL.md).
