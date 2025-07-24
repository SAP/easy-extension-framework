# Eclipse Setup Guide for SAP Commerce Cloud Development

***

## Prerequisites

Before you begin, ensure the following:

- SAP Commerce Cloud is installed on your local machine.
- You have cloned the repository containing the Easy extension(s) you intend to develop.

## Installing SAP Hybris Commerce Development Tools for Eclipse

1. Install the Eclipse Plugin for SAP Commerce to configure your workspace for local SAP Commerce development.
2. Refer to the official documentation: [SAP Hybris Commerce Eclipse Plugin](https://github.com/SAP/hybris-commerce-eclipse-plugin)

## Installing Groovy Development Tools

1. Open Eclipse and navigate to `Help` > `Eclipse Marketplace...`
2. Search for **Groovy** and install **Groovy Development Tools**.

   <img alt="Eclipse Marketplace" src="eclipse-marketplace.png"/>

   <u><strong>Figure</strong> | Eclipse Marketplace</u>

3. During installation, select only **Groovy Compiler 3.0** and confirm the selected features.

   <img alt="Groovy Compiler 3.0" src="confirm-selected-features.png"/>

   <u><strong>Figure</strong> | Select Groovy Compiler 3.0</u>

4. Review and accept the license agreements.

   <img alt="Review Licenses" src="review-licenses.png"/>

   <u><strong>Figure</strong> | Review Licenses</u>

5. If prompted with a security warning, click **Install Anyway**.

   <img alt="Install Anyway" src="security-warning.png"/>

   <u><strong>Figure</strong> | Install Anyway</u>

6. Once installation is complete, click **Restart Now** to restart Eclipse.

   <img alt="Restart Now" src="eclipse-restart.png"/>

   <u><strong>Figure</strong> | Restart Now</u>

## Importing Your Easy Extension

1. In Eclipse, go to `File` > `New` > `Groovy Project`.

   <img alt="Groovy Project" src="groovy-project-menu.png"/>

   <u><strong>Figure</strong> | Groovy Project Menu</u>

2. In the project wizard, uncheck **Use default location** and browse to your Easy extension folder.

   <img alt="Use default location" src="groovy-project-wizard-1.png"/>

   <u><strong>Figure</strong> | Uncheck Use default location</u>

3. Click **Next**.

   <img alt="Next" src="groovy-project-wizard-2.png"/>

   <u><strong>Figure</strong> | Click on Next</u>

4. Switch to the **Projects** tab, select **Classpath**, then click **Add**, choose **Select All**, and confirm with **OK**.

   <img alt="Select All" src="groovy-project-wizard-3.png"/>

   <u><strong>Figure</strong> | Select All</u>

5. Click **Finish** to complete the import. Your extension is now ready for development.

   <img alt="Extension is ready" src="groovy-project-wizard-4.png"/>

   <u><strong>Figure</strong> | Extension is ready</u>