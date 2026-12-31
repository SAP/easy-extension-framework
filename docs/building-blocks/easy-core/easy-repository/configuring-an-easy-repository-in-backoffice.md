# Configuring an Easy Repository in Backoffice

## Configuring a Local Repository
> Only for the development purpose

Easy Repositories can be configured from `SAP Commerce Backoffice` application. You can find dedicated section in Navigation Pane: `Easy > Easy Core > Repositories`

Here you can find list of all configured repositories. To add new one, use standard Backoffice approach, by:
- Clicking the `v` icon adjacent to `+` lists the types of repositories you can create.

  ![Easy Repository Navigation in Backoffice](../../../assets/images/backoffice-local-repository-navigation.png)

  *Figure  | Easy Repository Navigation in Backoffice*

- Selecting **Local Repository** opens the wizard

  ![Backoffice Create Local Repository Wizard](../../../assets/images/backoffice-local-repository-wizard.png)

  *Figure | Backoffice Create Local Repository Wizard*

- The Wizard displays a form with following form fields:

  *Table | Form fields for a Local Repository*

  | Property            | Required | Comments                                                                                     |
    |---------------------|----------|----------------------------------------------------------------------------------------------|
  | **Code**            | Yes      | Local repository code - user friendly - alphanumeric                                         |
  | **Name**            | Yes      | Local repository name - user friendly                                                        |
  | **Source Location** | Yes      | File system path on your computer pointing to the directory where your easy extensions exist |

- Fill in the details on the form displayed in the wizard. Click **Finish** to validate the source location. If valid, the data is saved; otherwise an error is shown.

## Configuring a Git Repository

Easy Repositories can be configured from `SAP Commerce Backoffice` application. You can find dedicated section in Navigation Pane: `Easy > Easy Core > Repositories`

Here you can find list of all configured repositories. To add new one, use standard Backoffice approach, by:

- Clicking the `v` icon adjacent to `+` lists the types of repositories you can create.

  ![Easy Repository Navigation in Backoffice](../../../assets/images/backoffice-repository-navigation.png)

  *Figure | Easy Repository Navigation in Backoffice*

- Selecting **Git Repository** opens the wizard

  ![Backoffice Create Git Repository Wizard](../../../assets/images/backoffice-git-repository-wizard.png)

  *Figure  | Backoffice Create Git Repository Wizard*

- The wizard displays a form with following fields:

  *Table | Form fields for a Git Repository*

  | Property       | Required | Comments                                           |
  |----------------|----------|----------------------------------------------------|
  | **Code**       | Yes      | Git repository code - user friendly - alphanumeric |
  | **Name**       | Yes      | Git repository name - user friendly                |
  | **Git URL**    | Yes      | Git repository URL starting from `https`           |
  | **Git Branch** | Yes      | Git repository branch, which will be cloned        |
  | **Login**      | No       | Git repository credential, login field             |
  | **Secret**     | No       | Git repository credential, secret field            |

- Fill in the details on the form displayed in the wizard. Click **Finish** to validate the Git configuration. If valid, the data is saved; otherwise an error is shown.


## Allowing Actions for All Extensions

With **Actions for All Extensions**, the extensions of a repository can be installed, reloaded or uninstalled all at once. It is `False` unless you change it, in the wizard or later at the repository. See [Actions for All Extensions of a Repository](../../../actions-for-all-extensions-of-a-repository.md).

> GitHub allows to generate **Personal Access Token** to access repositories. That should be used in a way that `username` is empty and token is inserted to `secret` field.