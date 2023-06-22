---
title: Configure Easy Extension Framework on an Existing SAP Commerce Cloud installation
---

This page describes the process to configure Easy Extension Framework in an exisitng SAP Commerce Cloud Installation.

The steps to install Easy Extension Framework on top of an existing SAP COmmerce Cloud installation are:
1. In `HYBRIS_BIN_DIR` directory:
    - Create the folder `custom` if not exists.
    - Move the following Easy Extension Framework extensions to `hybris/bin/custom`.
        - `easycore`
        - `easytype`
        - `easyrest`
        - `easybackoffice`
2. In `HYBRIS_CONFIG_DIR`
   - add the following extensions to `localextensions.xml`
      ```xml
        <extension name='easycore'/>
        <extension name='easytype'/>
        <extension name='easyrest'/>
        <extension name='easybackoffice'/>
      ```
3. In `HYBRIS_BIN_DIR/platform`
    - Set `ant` environment (if not alreayd done) by executing (`. ./setantenv.sh` or `setantenv.bat` whatever is applicable)
    - Execute build in `HYBRIS_BIN_DIR/platform` by executing 
      ```shell
      ant all
      ```
    - Execute System Update by executing 
      ```shell
        ant updatesystem
      ```
4. Start the SAP Commerce Cloud Server
5. Verify that SAP Commerce Cloud is working. To do this, you can:
   - Display the Admin Console: [https://localhost:9002](https://localhost:9002)
   - Display Backoffice: [https://localhost:9002/backoffice](https://localhost:9002/backoffice) (can take 15-20 seconds to start the first time)

6. Verify that the Easy Extension Framework Installation.
   - Display the Admin Console: [https://localhost:9002](https://localhost:9002) and login using your `admin` user credentials
   - Validate if there exists a tab with name `Easy`
   - On Click on `Easy` tab, you should see the following screen:

     <center><img src="{{ site.baseurl }}/assets/images/installation/validate-easy-installation.png" alt="Validate Easy Installation"/></center>
     <center><u><strong>Figure</strong> | Validate Easy Installation</u></center>
   - This confirms successfull installation of SAP Commerce Cloud with Easy Extension Framework.