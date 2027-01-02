# What's in This Release

This document describes the features and capabilities included in the first public release of Easy Extension Framework (version `2612`).

## Platform

### JDK 21
Easy Extension Framework `2612` is built on `JDK 21` compatible versions of SAP Commerce Cloud.

### Angular-based Easy HAC
The Easy HAC frontend is implemented using the Angular framework.

### Updated Swagger UI for Easy REST
The Swagger UI bundled with the `easyrest` extension is the latest available version.

## Features

### Dependency-Aware Extension Class Loading
Extensions are loaded in dependency order. The framework performs a topological sort of installed extensions based on their declared EASY dependencies before class loading begins. This ensures that an extension declared as a dependency is always loaded before the extensions that depend on it, regardless of the configured priorities.

### Reload of Dependent Extensions
After an installation or a reload of an extension, the framework also reloads the installed extensions that require it, on every node. Before, they still used the old classes and could fail. See [Reload of Dependent Extensions](reloading-an-easy-extension.md#reload-of-dependent-extensions). An existing system needs a system update.

### Actions for All Extensions of a Repository
All extensions of a repository can be installed, reloaded or uninstalled with one action, in the order of their dependencies. This is switched off until you allow it for a repository in Backoffice. See [Actions for All Extensions of a Repository](actions-for-all-extensions-of-a-repository.md). An existing system needs a system update.

### Admin API
Every operation of the Easy HAC is also available over the Admin API of SAP Commerce, below `/adminapi/easy`, with OAuth 2.0 and an OpenAPI description. It is switched off until you set `easy.adminapi.enabled=true`, and it needs the extension `adminapi`. No system update is needed. See [Admin API](admin-api.md).

### One-to-Many Relations
`easytypes.json` can define relations from one item to many, as `items.xml` does: with a collection or an ordered list, `partof`, a condition, and with types of SAP Commerce on each end. Before, only many-to-many relations were possible. An attribute that you have used for the foreign key can become a relation and keeps its values. See [One-to-many relations](building-blocks/easy-type/easy-relations.md#one-to-many-relations).

### Attributes of a Type with a Relation
If an extension adds attributes to a type of SAP Commerce and also a relation, its model class has the getters of both. Before, those of the attributes were missing.

### Lists and Maps in EasyBeans.groovy
A property of a bean that is a list or a map is set. Before, it was lost without a message. See [Lists and maps as properties](building-blocks/easy-core/easy-groovy-dsl.md#lists-and-maps-as-properties).

### Content Type of OCC Services
An Easy REST OCC service answers in the content type that you choose for it. Before, a text was always in quotes, and a stream failed. If a service with a content type other than `JSON` answers with a text and its callers expect the quotes, set its content type to `JSON`. See [Content Type of the Answer](building-blocks/easy-rest/easy-rest-occ.md#content-type-of-the-answer).

### Values for Enumerations of SAP Commerce
An extension can add values to an enumeration of SAP Commerce, such as `RefundReason`. Before, the installation failed. See [Adding an enumeration value](building-blocks/easy-type/easy-enumerations.md#adding-an-enumeration-value-to-an-existing-enumeration-type).

### Replaced Beans in Prototypes
A bean that takes the place of a bean of SAP Commerce through an alias now also gets into instances of prototypes that other beans already hold, for example the steps of an order cancellation. Before, these kept the old bean.

### Update of an Extension Whose Bean Is Replaced
An extension can be installed and updated while another one replaces one of its beans. Before, this failed. See [Reload of Dependent Extensions](reloading-an-easy-extension.md#reload-of-dependent-extensions).

### Types of a Removed Extension in Java
An easy extension can take over the types and items of an extension in Java. Before, a type such as `MyPaymentInfo`, which extends another type than `GenericItem`, did not get its model class. See [Moving a type from an extension in Java](building-blocks/easy-type/easy-item-types.md#moving-a-type-from-an-extension-in-java).

### Properties of Models in Groovy
`model.pk`, `model.itemtype` and `model.class` work for the models of easy extensions. Before, the first two were `null` and the last one failed.

### Size of Requests to Easy REST
The body of a request has a limit. See [Size of a request](building-blocks/easy-rest/index.md#size-of-a-request).

### Status of a Repository Update in a Cluster
The update of a repository is running until all nodes of the cluster are done. See [Status in a Cluster](updating-the-repository.md#status-in-a-cluster).

### Answer to a Failed Repository Update
If the update of a repository fails, the Easy HAC shows the reason. Before, it said that the repository was updated successfully. `/easyhac/installer/process` answers with the HTTP status `500`, and a synchronous `EasyInstaller.updateRepository` throws an `EasyCoreException` with the reason and the event id. See [Updating a Repository from HAC](updating-the-repository.md#updating-a-repository-from-hac).

### Install Wizard of the Easy HAC
**Install** in the wizard starts the installation. Before, it closed the wizard and sent nothing. The wizard starts with the stored values, checks the required ones, keeps secrets that you do not enter again, and stays open with the reasons if the installation is refused. The Easy HAC no longer sends the values of secret settings to the browser, also not to administrators. It only names them in `hiddenSettings`. See [Required and stored values](building-blocks/easy-core/easy-installer/easy-installation-wizard.md#required-and-stored-values).

### Questions before an Action in the Easy HAC
Before an uninstallation, before a reload that also reloads other extensions, and before the way back to an older release, the Easy HAC says what will happen and asks. An uninstallation that is not possible is refused at once, also over the Admin API. Before, an event started and failed. See [Uninstalling an Extension from HAC](uninstalling-an-easy-extension.md#uninstalling-an-extension-from-hac). An extension of a system repository that is not installed can be installed from its details. Users who may only look get no buttons for actions.

### States and Messages of the Easy HAC
The page says whether it is loading, whether the extensions could not be loaded, whether a repository was never fetched and whether its last update has failed. Before, it showed an empty list in all these cases. An error stays until you close it or until the action works. If the connection is lost, the page says so and tries again with longer pauses.

### Pages of the Easy HAC
The Easy tab has two pages: **Extensions** (`/easyhac/extensions/`) with the extensions of all repositories, and **Repositories** (`/easyhac/repositories/`). The address has the chosen repository, the search and the open extension, so you can send a link to an extension, reload the page and go back. The help on the right is now a link to the guides. Below 800 pixels the lists and dialogs fit the screen without scrolling sideways. Dates and numbers follow the language of the browser. Texts can be added for other languages, English is the only one so far.

The pages need the same groups as before. A user without them sees a page that names the groups. Before, it was a JSON text.

### Grid View for Easy Extensions
The Easy HAC extensions list supports a grid view in addition to the list view.

### Icon Image for Easy Extensions
Easy Extensions support an icon image, displayed in the Backoffice extensions list. The icon is configured via the `thumbnail` field in `easy.json` and accepts:

- A **URL** pointing to a remote image (e.g. `https://example.com/icon.png`). The URL is stored directly on the media item.
- A **local filename** relative to the extension directory (e.g. `thumbnail.png`). The file is uploaded to the SAP Commerce Cloud `images` media folder on first installation.
- **Auto-detection**: if `thumbnail` is not set but a file named `thumbnail.png` exists in the extension directory, it is used automatically.

Extensions without an icon fall back to a default icon.

### API Key Status Widget in Backoffice
The API Key Status widget provides a compact, context-aware UI for managing Easy REST API keys from Backoffice:

- **No-key state**: when no primary or secondary key exists, a single "No key available. Generate a new key." message is shown.
- **Key-set state**: only the expiry date is shown for each present key.
- **Contextual action button**: labelled **Generate** when no keys exist, **Rotate** when at least one key is present.
- The action button is pinned to the widget footer, right-aligned.
- The Client ID label sits above the input field following SAP Commerce editor-area conventions, with a clickable tooltip icon.

### Installed Version Display for System Repository Extensions
Extensions sourced from a system repository now show the currently installed release tag in the Easy HAC UI — in the extension card, row, grid, list, and detail views.

The repository can already have a newer release than its installed extensions, for example after a system update, or after another extension was upgraded. Each extension therefore keeps the release that it was installed from. The detail view shows it, and offers the upgrade to the selected release.

**Upgrade** and **Downgrade** set the repository to the selected release, wait until all nodes have updated it, and then install the extension from it. If the extension has settings, the installation wizard asks for them. The other extensions of the repository stay as they are. **Reload** loads the installed files again and does not change the release.

For an extension that was installed before the framework stored its release, the detail view shows the revision if the repository has moved on since then. Its release is shown again after the upgrade.

### Auto-Install Extensions on System Initialization
System repository extensions can be flagged with `installOnInit: true` in `easy.json`. Extensions with this flag are automatically installed when the SAP Commerce system is initialized or updated, removing the need for manual installation after a fresh setup. In any other repository the flag is ignored.

### Extension Validation Interceptor
A new `EasyExtensionValidateInterceptor` runs on every save of an `EasyExtensionModel` to enforce invariants before the model is persisted, preventing invalid extension state from reaching the database.

### API Key Generation Scoped to Client ID
The `generateApiKey` method in `EasyApiKeyService` now accepts the client ID as a parameter, allowing the generated key to be deterministically scoped to a specific API client.

### Roles in the Easy HAC
Users who are not in `admingroup` can use the Easy tab with the groups `hac_console_easy_viewer` and `hac_console_easy_admin`. See [Users of the Easy tab](building-blocks/easy-core/easy-installer/index.md#users-of-the-easy-tab). An existing system needs a system update to get them.

### Changes for Easy REST services
- The server cache stores an answer for each user and for the complete request. See [Caching](building-blocks/easy-rest/index.md#caching).
- An exception in a controller is answered with a fixed text. See [Error management](building-blocks/easy-rest/index.md#error-management).
- A service without an authentication method in a service group with allowed groups is closed. See [Allowed groups](building-blocks/easy-rest/index.md#allowed-groups).
- A JSON Web Token of a user who may no longer sign in is refused.
- The project data of `easyrest` and `easyrestocc` no longer creates the sample services of the groups `Test` and `Test OCC`. They had no code behind them. See [Upgrading](upgrading.md) to remove them from an existing system.

### Changes for OCC services
- With `easyrestocc`, SAP Commerce reads the requests and writes the answers as without the framework. Only the attributes that easy extensions add to a WsDTO are added to the JSON.
- An attribute that is added to a WsDTO is also in objects that appear several times in one answer.

### Repositories with a rewritten history
An update of a Git repository takes the state of the branch as it is, also after a force push. Before, both histories were merged, which could leave conflicts in the files.
The branch and the URL of a repository can also be changed, and changed back to a branch that was used before.

### Unmet requirements are shown at once
If an extension can't be installed, HAC shows all reasons when you click **Install**, for example a required extension that is not installed or a wrong type code. Before, the installation was started and the reason was only in the event logs.
A requirement without a group ID in `easy.json`, such as `"easy": ["demo"]`, is now also checked. Before, it was enough that the extension was in a repository, and it could be uninstalled while others needed it.

### Leaving out extensions of a repository
**Install all** in HAC has a checkbox for each extension, so that you can leave some out. The relations and type codes of all selected extensions are checked before the first one is installed. See [Leaving Out Extensions](actions-for-all-extensions-of-a-repository.md#leaving-out-extensions).

### Widgets and perspectives for the Backoffice
An easy extension can bring its own widgets, actions, editors, perspectives and beans for the Backoffice, without a build or a restart. An uninstallation takes them away again. Before, only configurations and labels were possible. See [Easy Backoffice](building-blocks/easy-backoffice.md#adding-widgets-actions-and-editors).

### Configurations stay after a reset of the Backoffice
A reset of the Backoffice configuration took away the configurations of all easy extensions until they were installed or reloaded again. Now they are added again in the same step. If they are missing at the start of a node, they are added then. See [Easy Backoffice](building-blocks/easy-backoffice.md#when-the-backoffice-is-reset).

### Labels without a Backoffice configuration
The labels of an extension are loaded without a file `*-backoffice-config.xml` too, and they are gone after an uninstallation.

### Several extensions for the same Backoffice page
Several easy extensions can configure the same page of the Backoffice. Their entries are merged. See [Several extensions for the same page](building-blocks/easy-backoffice.md#several-extensions-for-the-same-page).

### Values of easy enumerations
A value of an easy enumeration can have the same code as a value of another enumeration.

### Several extensions that replace the same bean
If one of them is installed or reloaded again, the others still call the bean below them. Before, a later one could call itself forever. Their beans are created again in this case. See [Several extensions and uninstallation](building-blocks/easy-core/easy-groovy-dsl.md#several-extensions-and-uninstallation).

### New attributes for CMS components
An easy extension can add an attribute to a type of a CMS component. The pages in OCC show it. Before, OCC answered pages with such a component with an error.

### Order of the tasks of an installation
The tasks always run in the order in which they were created. Before, two tasks from the same millisecond could change places.

### New attributes for abstract types, and in a cluster
An easy extension can add an attribute to an abstract type such as `AbstractOrderEntry`. The tables of all subtypes get its column. Before, no table got it. Each node of a cluster can read a new attribute at once, also from items in its cache. Searches for a type with subtypes, for example `AbstractOrder`, work directly after an extension has changed it. An attribute that an older version has created without a column is not repaired.

### New versions of an extension and their classes
- An extension can use a new class member of another extension as soon as the other one is updated. Before, its installation failed with "Cannot find matching method" until a restart, if it is compiled with `@CompileStatic`.
- The classes of old versions leave the memory. Before, Spring and SAP Commerce kept the classes of every version that was ever installed, and the metaspace grew with each installation until a restart.

### Values of dynamic attributes
The getter and the setter that the framework writes for a dynamic attribute, and `modelService.getAttributeValue` and `setAttributeValue`, call its attribute handler. Before, the attribute always was `null`. If your own model class reads a dynamic attribute with `getPropertyValue`, as in earlier versions of the documentation, change it to `getDynamicValue(this, ...)`. See [Implementing the Attribute Handler](building-blocks/easy-type/easy-item-types.md#implementing-the-attribute-handler-for-a-dynamic-attribute-defined-in-easy-item).

### Failed installations in a cluster
If the installation or the update of an easy extension fails on the master node, the other nodes do not run it any more. Before, they ran it too. They could load the beans of an extension that is not installed, and for a moment no cart could be created if the extension has a dynamic attribute for carts.

### Dynamic attributes after an uninstallation
The dynamic attributes of an easy extension are removed when it is uninstalled, when a new version does not have them any more, and when an installation fails. Before, they stayed without their attribute handler. After the next restart no item of the type could be created, for example no cart. If a shop has this problem already, install the extension again and then uninstall it. See [Uninstalling an Easy Extension](uninstalling-an-easy-extension.md#4-easy-type).

### Dynamic attributes while an extension is not loaded
`ant updatesystem` works while an extension with a dynamic attribute for carts or orders is installed. Before, it failed with "cannot find spring bean", and the extension had to be uninstalled first. Carts and orders can also be used if such an extension could not be loaded at the start of a server. Only the dynamic attribute itself can't be read or written then. See [While the extension is not loaded](building-blocks/easy-type/easy-item-types.md#while-the-extension-is-not-loaded).

### Extensions after a system update with Ant
`ant updatesystem` and `ant initialize` no longer start to load the installed easy extensions at their end. They are loaded at the next start of the server, as before. Until now, Ant ended while they were being loaded, and most of their events kept the status `RUNNING` forever. An update from the administration console still loads them at once. Events that are left from earlier updates do no harm.

### CSRF Tokens in Easy REST
A service that checks the CSRF token does so for each path. Only the page of Swagger UI itself needs no token.

### Configuration Values in ImpEx
A value of the installation wizard is always one line in the ImpEx files of an extension. Each line break becomes a space. See [Easy Configuration in ImpEx files](building-blocks/easy-core/easy-installer/easy-installation-wizard.md#easy-configuration-in-impex-files).

### Addresses of Repositories in Logs
The logs and the events of a repository show its address without login and parameters. Debug logs no longer have the values of an installation or the CSRF token. If an ImpEx line can't be imported, the log of the event shows it with the name of a configuration value, such as `$easy-config.apiKey`, instead of the value.

### Data for Viewers in the Easy HAC
Members of `hac_console_easy_viewer` no longer get the login of a repository and the configuration of an extension. The address of a repository is shown without a login in it. See [Users of the Easy tab](building-blocks/easy-core/easy-installer/index.md#users-of-the-easy-tab).

### Signed Out JSON Web Tokens
The list of tokens that are not valid any more has one entry for a token, in whichever way its signature is written.

### Key for JSON Web Tokens
JSON Web Tokens need a key pair of your own. With the one that comes with the framework, no tokens are made or accepted, unless `easycore.jwt.shipped.key.allowed` is `true` on a local computer. See [Key for JSON Web Tokens](building-blocks/easy-rest/index.md#key-for-json-web-tokens).
