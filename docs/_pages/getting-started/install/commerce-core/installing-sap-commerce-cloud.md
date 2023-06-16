---
title: Installing SAP Commerce Cloud v2211
---

**Note:** SAP Commerce Cloud 2211 requires Java 17  or newer.

The following instructions describe how to install and configure SAP Commerce Cloud release 2211. In these instructions, SAP Commerce Cloud is installed to your local computer, so `localhost` is used in the browser URLs.

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

## Important Disclaimers

- SAP Commerce Cloud ships with all users inactive and without passwords. These users may need to be restored for certain back end functionality to work. For example, although you will be able to add products to cart and check out, certain users are required to fulfill orders with Order Management as used in the default cx recipe. For more information, and for a sample ImpEx that enables such users, see [Setting Passwords for Default Users](https://help.sap.com/docs/SAP_COMMERCE_CLOUD_PUBLIC_CLOUD/ddc1ef9fc7fa48cb90f2b57c061a4012/c5d463ec2fbb45b2a7aef664df42d2dc.html) on the SAP Help Portal.

- SAP Commerce Cloud ships without a default admin password. You must specify a password when running recipe commands, or you can specify a password in a file named `custom.properties` that is stored in `CXCOMM*\installer\customconfig`. The sample `custom.properties` file included in these instructions contains the default password `nimda`. We strongly recommend you change this password to suit your requirements, as it should not be used for production servers. For more information, see [{% assign linkedpage = site.pages | where: "name", "setting-admin-password-with-a-recipe.md" %}{{linkedpage[0].title }}]({{site.baseurl}}{% link _pages/getting-started/install/commerce-core/setting-admin-password-with-a-recipe.md %}).

- The sample custom properties file supplied here is for evaluation purposes only. We strongly recommend that a professional SAP Commerce Cloud administrator review these settings to suit your requirements, as they should not be used for production servers.
  
## Installation Instructions

Summary:

- Step 1: Download, unzip, and create the new recipe
- Step 2: Build and initialize the recipe
- Step 4: Update system and user credentials (optional)
  
### Step 1: Downloading, Unzipping, and Creating the New Recipe

1. Download and unzip the following files:

   - SAP Commerce Cloud V2 2211 (Latest available Patch Level) from the [SAP Software Downloads web site](https://launchpad.support.sap.com/#/softwarecenter/template/products/%20_APP=00200682500000001943&_EVENT=DISPHIER&HEADER=Y&FUNCTIONBAR=N&EVENT=TREE&NE=NAVIGATE&ENR=73554900100900007112&V=INST&TA=ACTUAL&PAGE=SEARCH/SAP%20COMMERCE%20CLOUD%20V2%202211).
   - Easy Extension Framework extensions from the [Easy Extension Framework GitHub Release page](https://github.com/SAP/easy-extension-framework/releases).

2. In `hybris/bin`:
   - Create the folder `custom`.
   - Move the Easy Extension Framework extensions to `hybris/bin/custom`.

3. In the `installer/recipes` folder:
   - Duplicate the `cx` folder.
   - Change the name of the duplicate folder to `cx-easy`.

4. In the new `cx-easy` folder:
   - Open `build.gradle` with a text editor.
   - Add the following code in the list of extensions.
        ```gradle
            extName 'easycore',
            extName 'easyrest',
            extName 'easytype',
            extName 'easybackoffice',
        ```
   - Save and close the file.   

### Step 2: Building and Initialize the New Recipe

1. Open a terminal or command prompt window inside the `installer` folder.

1. Set up the recipe using the following command:

   `./install.sh -r cx-easy`
  
   If you are using Windows, change `./install.sh` to `install.bat`.

1. Initialize the system using the following command:
  
   `./install.sh -r cx-easy initialize`

1. Start SAP Commerce Cloud using the following command:

   `./install.sh -r easy start`

   (Startup may take approximately 30 minutes, depending on your system.)

1. Verify that SAP Commerce Cloud is working. To do this, you can:
   - Display the Admin Console: [https://localhost:9002](https://localhost:9002)
   - Display Backoffice: [https://localhost:9002/backoffice](https://localhost:9002/backoffice) (can take 15-20 seconds to start the first time)

1. Verify that the Easy Extension Framework Installation.
   - Display the Admin Console: [https://localhost:9002](https://localhost:9002) and login using your `admin` user credentials
   - Validate if there exists a tab with name `Easy`
   - On Click on `Easy` tab, you should see the following screen:

        ![Validate Easy Installation]({{ site.baseurl }}/assets/images/installation/validate-easy-installation.png)
   - This confirms successfull installation of SAP Commerce Cloud with Easy Extension Framework.