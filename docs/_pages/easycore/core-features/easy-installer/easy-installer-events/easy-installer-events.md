---
title: Easy Installer Events
---
An Easy Installer Event indicates the Easy installer the activities or tasks to perform.

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

# Type of Easy Installer Events
There are following Easy Installer Events defined in the Easy Extension Framework:
### Update Repository
The `Update Repository` event performs the checkout of the latest contents of an `Easy Repository` as per the definitions condifured in the database. The process of updating a repository works as showcased in the diagram below:

<center><img src="{{site.baseurl}}/assets/images/installer/update-repository/process.png" alt="Update Repository Process in Easy Installer"/></center>
<center><u><strong>Figure</strong> | Update Repository Process in Easy Installer</u></center>

For more details refer to the [Update Repository]({{site.baseurl}}/update-repository.md) documentation.

### Install Extension
The `Install Extension` event executes on the last updated extension directory of the easy repository that exists in the `Temp` directory of the `SAP Commerce Cloud` server. It performs a chain of installation tasks as showcased in the diagram below:

<center><img src="{{site.baseurl}}/assets/images/installer/install-extension/process.png" alt="Install Extension Process in Easy Installer"/></center>
<center><u><strong>Figure</strong> | Install Extension Process in Easy Installer</u></center>

For more details refer to the [Install Extension]({{site.baseurl}}/install-extension.md) documentation.

### Reinstall Extension
The `Reinstall Extension` event executes on the last installed easy extension directory that exists in the `Data` directory of the `SAP Commerce Cloud` server. It performs a chain of re-installation tasks as showcased in the diagram below:

<center><img src="{{site.baseurl}}/assets/images/installer/reinstall-extension/process.png" alt="Reinstall Extension Process in Easy Installer"/></center>
<center><u><strong>Figure</strong> | Reinstall Extension Process in Easy Installer</u></center>

The Reinstall Extension event is very similar to the install event. It skips some of the installation tasks as those are to be executed once only with installation. For more details refer to the [Reinstall Extension]({{site.baseurl}}/reinstall-extension.md) documentation.

### Uninstall Extension
The `Uninstall Extension` event executes on the last installed easy extension directory that exists in the `Data` directory of the `SAP Commerce Cloud` server. It performs a chain of uninstallation tasks as showcased in the diagram below:

<center><img src="{{site.baseurl}}/assets/images/installer/uninstall-extension/process.png" alt="Uninstall Extension Process in Easy Installer"/></center>
<center><u><strong>Figure</strong> | Uninstall Extension Process in Easy Installer</u></center>

For more details refer to the [Uninstall Extension]({{site.baseurl}}/uninstall-extension.md) documentation.