---
title: Using Easy Installer Recipe
---

The Easy Extension Framework project includes an installer recipe `cx-easy` based on standard `cx` recipe to install the SAP Commerce Cloud with Easy Extension Framework.

## Installation Instructions

Summary:

- Step 1: Download and Extract SAP Commerce Cloud artifact
- Step 2: Add `cx-easy` recipe to the installer
- Step 3: Add Easy Extension Framework extensions to your installation
- Step 4: Build & Initialize the Recipe
- Step 5: Verify Easy Extension Framework Installation

### Step 1: Download & Extract

Download and unzip SAP Commerce Cloud V2 2211 (Latest available Patch Level) from the [SAP Software Downloads web site](https://launchpad.support.sap.com/#/softwarecenter/template/products/%20_APP=00200682500000001943&_EVENT=DISPHIER&HEADER=Y&FUNCTIONBAR=N&EVENT=TREE&NE=NAVIGATE&ENR=73554900100900007112&V=INST&TA=ACTUAL&PAGE=SEARCH/SAP%20COMMERCE%20CLOUD%20V2%202211).

### Step 2: Add `cx-easy` recipe to the installer
Copy the [installer recipe](https://github.com/SAP/easy-extension-framework/tree/main/installer/recipes/cx-easy) contents to `HYBRIS_HOME/installer/recipes/`

### Step 3: Add Easy Extension Framework extensions to your installation
In `HYBRIS_BIN_DIR` directory:
- Create the folder `custom` if not exists.
- Move the following Easy Extension Framework extensions to `hybris/bin/custom`.
    - `easycore`
    - `easytype`
    - `easyrest`
    - `easybackoffice`

### Step 4: Build and Initialize the Recipe
1. Open a terminal or command prompt window inside the `installer` folder.

2. Set up the recipe using the following command:

   ```shell
   ./install.sh -r cx-easy -A initAdminPassword=[password]
   ```
   If you are using Windows, change `./install.sh` to `install.bat`.

3. Initialize the system using the following command:
  
   ```shell
   ./install.sh -r cx-easy initialize -A initAdminPassword=[password]
   ```
4. Start SAP Commerce Cloud using the following command:

   ```shell
   ./install.sh -r cx-easy start
   ```
   (Startup may take approximately 30 minutes, depending on your system.)

5. Verify that SAP Commerce Cloud is working. To do this, you can:
   - Display the Admin Console: [https://localhost:9002](https://localhost:9002)
   - Display Backoffice: [https://localhost:9002/backoffice](https://localhost:9002/backoffice) (can take 15-20 seconds to start the first time)

### Step 5: Verify Easy Extension Framework Installation
   - Display the Admin Console: [https://localhost:9002](https://localhost:9002) and login using your `admin` user credentials
   - Validate if there exists a tab with name `Easy`
   - On Click on `Easy` tab, you should see the following screen:

     <center><img src="{{ site.baseurl }}/assets/images/installation/validate-easy-installation.png" alt="Validate Easy Installation"/></center>
     <center><u><strong>Figure</strong> | Validate Easy Installation</u></center>
   - This confirms successfull installation of SAP Commerce Cloud with Easy Extension Framework.
