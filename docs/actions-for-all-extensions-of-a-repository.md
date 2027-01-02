# Actions for All Extensions of a Repository

You can install, reload or uninstall all easy extensions of a repository with one action. The framework processes them one after the other, in the order of the dependencies in their `easy.json` (`requires`):

| Action | Extensions | Order |
|---|---|---|
| **Install all** | Those that are not installed, and those whose installed revision is not the available one | Each after the extensions that it requires |
| **Reload all** | All that are installed | Each after the extensions that it requires |
| **Uninstall all** | All that are installed | Each before the extensions that it requires |

Extensions that are orphaned, so no longer in the repository, are not installed. They are reloaded and uninstalled with the others.

!!! note
    The revision of an extension is the commit of its repository. After an update of the repository with a new commit, all its extensions have a new revision, and **Install all** installs all of them again.

## Allowing the Actions

The actions are switched off for every repository, because one click can change a whole shop. A user who may edit repositories can allow them in Backoffice:

1. Open `Easy > Easy Core > Repositories` and select the repository.
2. Set **Actions for All Extensions** to `True`, and save.

The switch is for all three actions. Without it, HAC shows no buttons for them, and the installer and the API refuse them. In ImpEx it is the attribute `bulkOperationsEnabled`:

```impex
UPDATE EasyRepository; code[unique = true]; bulkOperationsEnabled
                     ; my-repository      ; true
```

After an update to a version of the framework that has these actions, run a system update.

## Using the Actions in HAC

1. Open **Easy > Repositories** and select the repository.
2. Update the repository, so that its latest extensions are known.
3. Click **Install all**, **Reload all** or **Uninstall all**. The page only offers what has something to do:
    - Before the first update of the repository there are no buttons, because its extensions are not known yet.
    - **Install all** is available if an extension is not installed, or if another version or commit of it is available.
    - **Reload all** and **Uninstall all** are available if at least one extension is installed.
4. A dialog lists the extensions in the order in which they are processed. Check the list and confirm.

For **Install all**, each extension has a checkbox, and all are selected. Clear the checkbox of an extension to leave it out, for example if it requires an extension of another repository that is not installed. After each change, the server checks the selection again. Each problem is shown at the extension that has it, for example that it requires one that you have left out. **Install all** is only possible when no problem is left.

The page shows the progress. **View Event Logs** lists the extensions that were processed, each with its status and its own log.

The dialog does not ask for configurations. If an extension has a configuration schema, the configuration of its last installation is used. If it was never installed, install it alone first, or send the configuration with the [API](#using-the-actions-over-the-api).

The users need the same rights as for the actions of a single extension, see [Users of the Easy tab](building-blocks/easy-core/easy-installer/index.md#users-of-the-easy-tab).

## Leaving Out Extensions

**Install all** can leave out extensions of the repository. They stay as they are, also if they are installed and have a newer revision. Their problems do not count.

An extension that another selected one requires can only be left out if it is installed. An id that the repository does not have is refused.

## Checks Before the Start

The framework checks these points before it changes anything. If one of them fails, no extension is processed, and all problems are named:

- The actions are allowed for the repository.
- No other event for the repository or one of its extensions is running.
- No extensions require each other.
- For an installation: the `easyVersion` of all extensions is supported, the required extensions of SAP Commerce are deployed, everything that the extensions require is installed or part of this installation, all configurations are valid, and the files of all extensions pass the same checks as for a single installation, for example of the relations and type codes in `easytypes.json`.
- For an uninstallation: no installed extension of another repository requires one of them. The extensions of a system repository can't be uninstalled while the locking of system items is enabled.

All other checks of an extension are made when its turn comes.

## If an Extension Fails

The event has the status `FAILED`, and its log names the extensions that failed and those that were left out. What was done before stays as it is.

- **Install all** goes on, but leaves out the extensions that require the failed one.
- **Uninstall all** goes on, but leaves out the extensions that the failed one still requires.
- **Reload all** goes on with all other extensions.

Correct the problem and start the action again. **Install all** then only takes the extensions that are missing.

## In a Cluster

The master node processes the extensions. It goes on with the next one when all nodes are done with the one before, so each node also has the right order.

It waits no longer than `easy.repository.operation.timeout.seconds` (default `1800`) for the nodes. If nothing at all has happened for twice as long, for example because the master node has stopped, the event is `FAILED`, and the repository can be used again. Reload or install the extensions again then.

## Using the Actions over the API

The [Admin API](admin-api.md) has the three actions and the list of what they would do. It is for administrators and pipelines.

As an alternative, the easy extension `easyapi` of the [samples](https://github.com/SAP-samples/easy-extension-samples) has a REST service for each action:

| Method | Path below `/easyrest` |
|---|---|
| POST | `easyapi/repository/{repositoryCode}/install` |
| POST | `easyapi/repository/{repositoryCode}/reinstall` |
| POST | `easyapi/repository/{repositoryCode}/uninstall` |

To leave out extensions of an installation, name their ids in the parameter `exclude`, for example `install?exclude=demo,demobase`. The switch in Backoffice counts here too. See the guide of that extension for the API key, the body with the configurations, and the status of an event.
